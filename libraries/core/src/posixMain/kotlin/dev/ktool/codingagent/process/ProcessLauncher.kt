@file:OptIn(ExperimentalForeignApi::class)

package dev.ktool.codingagent.process

import dev.ktool.codingagent.AgentProcessException
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.CPointerVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.cstr
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.refTo
import kotlinx.cinterop.toCValues
import platform.posix.close
import platform.posix.dup2
import platform.posix.execvp
import platform.posix.fcntl
import platform.posix.fork
import platform.posix.pipe
import platform.posix.pid_t
import platform.posix.setenv
import platform.posix._exit

/**
 * POSIX process launcher using `fork`/`execvp`.
 *
 * When [captureText] is `true`, stdin/stdout/stderr are redirected through pipes.
 * Otherwise the child inherits the parent's standard descriptors.
 */
@Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
internal actual object ProcessLauncher {

    actual fun start(
        command: List<String>,
        captureText: Boolean,
        environment: Map<String, String>,
    ): NativeAgentProcess {
        if (command.isEmpty()) {
            throw AgentProcessException("Command must not be empty")
        }

        return if (captureText) {
            startWithPipes(command, environment)
        } else {
            startInheritStdio(command, environment)
        }
    }

    private fun startInheritStdio(command: List<String>, environment: Map<String, String>): NativeAgentProcess {
        val program = command.first()
        val pid = fork()
        if (pid < 0) {
            throw AgentProcessException("Failed to fork process")
        }
        if (pid == 0) {
            memScoped {
                applyEnvironment(environment)
                execvp(program, buildArgv(command))
                _exit(127)
            }
        }
        return NativeAgentProcess(PosixProcessHandle(pid))
    }

    private fun startWithPipes(command: List<String>, environment: Map<String, String>): NativeAgentProcess {
        val program = command.first()
        val stdinPipe = IntArray(2)
        val stdoutPipe = IntArray(2)
        val stderrPipe = IntArray(2)

        if (pipe(stdinPipe.refTo(0)) != 0 || pipe(stdoutPipe.refTo(0)) != 0 || pipe(stderrPipe.refTo(0)) != 0) {
            closePipe(stdinPipe)
            closePipe(stdoutPipe)
            closePipe(stderrPipe)
            throw AgentProcessException("Failed to create pipes")
        }

        // Ensure parent-side ends are not inherited by the child.
        setCloseOnExec(stdinPipe[1])
        setCloseOnExec(stdoutPipe[0])
        setCloseOnExec(stderrPipe[0])

        val pid = fork()
        if (pid < 0) {
            closePipe(stdinPipe)
            closePipe(stdoutPipe)
            closePipe(stderrPipe)
            throw AgentProcessException("Failed to fork process")
        }

        if (pid == 0) {
            memScoped {
                close(stdinPipe[1])
                close(stdoutPipe[0])
                close(stderrPipe[0])

                dup2(stdinPipe[0], 0)
                dup2(stdoutPipe[1], 1)
                dup2(stderrPipe[1], 2)

                close(stdinPipe[0])
                close(stdoutPipe[1])
                close(stderrPipe[1])

                applyEnvironment(environment)
                execvp(program, buildArgv(command))
                _exit(127)
            }
        }

        // Parent process.
        close(stdinPipe[0])
        close(stdoutPipe[1])
        close(stderrPipe[1])

        val handle = PosixProcessHandle(pid)
        val stdin = PosixWriteChannel(stdinPipe[1])
        val stdout = PosixReadChannel(stdoutPipe[0])
        val stderr = PosixReadChannel(stderrPipe[0])
        stderr.drainToNull()

        return NativeTextAgentProcess(handle, stdin, stdout)
    }

    private fun setCloseOnExec(fd: Int) {
        // F_SETFD == 2, FD_CLOEXEC == 1 on POSIX.
        fcntl(fd, 2, 1)
    }

    private fun closePipe(pipe: IntArray) {
        if (pipe.size >= 2) {
            close(pipe[0])
            close(pipe[1])
        }
    }

    private fun kotlinx.cinterop.MemScope.buildArgv(command: List<String>): kotlinx.cinterop.CValues<CPointerVar<ByteVar>> {
        val pointers = command.map { it.cstr.ptr } + null as CPointer<ByteVar>?
        return pointers.toCValues()
    }

    private fun applyEnvironment(environment: Map<String, String>) {
        environment.forEach { (name, value) ->
            setenv(name, value, 1)
        }
    }
}
