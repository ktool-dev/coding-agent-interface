@file:OptIn(ExperimentalForeignApi::class)

package dev.ktool.codingagent.process

import dev.ktool.codingagent.AgentProcessException
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.pin
import kotlinx.cinterop.ptr
import kotlinx.cinterop.sizeOf
import kotlinx.cinterop.toCValues
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import platform.posix._exit
import platform.windows.BOOL
import platform.windows.CloseHandle
import platform.windows.CreatePipe
import platform.windows.CreateProcessA
import platform.windows.DWORD
import platform.windows.DWORDVar
import platform.windows.FALSE
import platform.windows.GetExitCodeProcess
import platform.windows.HANDLE
import platform.windows.HANDLEVar
import platform.windows.INFINITE
import platform.windows.LPSECURITY_ATTRIBUTES
import platform.windows.LPSTARTUPINFOA
import platform.windows.PROCESS_INFORMATION
import platform.windows.ReadFile
import platform.windows.SECURITY_ATTRIBUTES
import platform.windows.STARTF_USESTDHANDLES
import platform.windows.STARTUPINFOA
import platform.windows.SetHandleInformation
import platform.windows.TerminateProcess
import platform.windows.WaitForSingleObject
import platform.windows.WriteFile

/**
 * Windows process launcher using `CreateProcessA` with anonymous pipes.
 *
 * When [captureText] is `true`, stdin/stdout/stderr are redirected through anonymous pipes.
 * Otherwise the child inherits the parent's standard handles.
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
        return memScoped {
            val processInfo = alloc<PROCESS_INFORMATION>()
            val startupInfo = alloc<STARTUPINFOA>()
            startupInfo.cb = sizeOf<STARTUPINFOA>().toUInt()

            val commandLine = quoteWindowsCommandLine(command)
            val commandLineBuffer = toCommandLineBuffer(commandLine)
            val environmentBuffer = buildEnvironmentBuffer(environment)

            val result = CreateProcessA(
                null,
                commandLineBuffer,
                null,
                null,
                TRUE,
                0u,
                environmentBuffer,
                null,
                startupInfo.ptr,
                processInfo.ptr,
            )

            if (result == FALSE) {
                throw AgentProcessException(
                    "Failed to start process: ${command.joinToString(" ")}",
                )
            }

            CloseHandle(processInfo.hThread)
            val handle = WindowsProcessHandle(processInfo.hProcess, processInfo.dwProcessId)
            NativeAgentProcess(handle)
        }
    }

    private fun startWithPipes(command: List<String>, environment: Map<String, String>): NativeAgentProcess {
        return memScoped {
            val securityAttributes = alloc<SECURITY_ATTRIBUTES>()
            securityAttributes.nLength = sizeOf<SECURITY_ATTRIBUTES>().toUInt()
            securityAttributes.bInheritHandle = TRUE
            securityAttributes.lpSecurityDescriptor = null

            val stdinRead = alloc<HANDLEVar>()
            val stdinWrite = alloc<HANDLEVar>()
            val stdoutRead = alloc<HANDLEVar>()
            val stdoutWrite = alloc<HANDLEVar>()
            val stderrRead = alloc<HANDLEVar>()
            val stderrWrite = alloc<HANDLEVar>()

            if (
                CreatePipe(stdinRead.ptr, stdinWrite.ptr, securityAttributes.ptr, 0u) == FALSE ||
                CreatePipe(stdoutRead.ptr, stdoutWrite.ptr, securityAttributes.ptr, 0u) == FALSE ||
                CreatePipe(stderrRead.ptr, stderrWrite.ptr, securityAttributes.ptr, 0u) == FALSE
            ) {
                closeHandle(stdinRead.value)
                closeHandle(stdinWrite.value)
                closeHandle(stdoutRead.value)
                closeHandle(stdoutWrite.value)
                closeHandle(stderrRead.value)
                closeHandle(stderrWrite.value)
                throw AgentProcessException("Failed to create pipes")
            }

            // Ensure the parent-side handles are not inherited.
            SetHandleInformation(stdinWrite.value, HANDLE_FLAG_INHERIT, 0u)
            SetHandleInformation(stdoutRead.value, HANDLE_FLAG_INHERIT, 0u)
            SetHandleInformation(stderrRead.value, HANDLE_FLAG_INHERIT, 0u)

            val processInfo = alloc<PROCESS_INFORMATION>()
            val startupInfo = alloc<STARTUPINFOA>()
            startupInfo.cb = sizeOf<STARTUPINFOA>().toUInt()
            startupInfo.dwFlags = STARTF_USESTDHANDLES.toUInt()
            startupInfo.hStdInput = stdinRead.value
            startupInfo.hStdOutput = stdoutWrite.value
            startupInfo.hStdError = stderrWrite.value

            val commandLine = quoteWindowsCommandLine(command)
            val commandLineBuffer = toCommandLineBuffer(commandLine)
            val environmentBuffer = buildEnvironmentBuffer(environment)

            val result = CreateProcessA(
                null,
                commandLineBuffer,
                null,
                null,
                TRUE,
                0u,
                environmentBuffer,
                null,
                startupInfo.ptr,
                processInfo.ptr,
            )

            // Close child-side handles in the parent.
            closeHandle(stdinRead.value)
            closeHandle(stdoutWrite.value)
            closeHandle(stderrWrite.value)

            if (result == FALSE) {
                closeHandle(stdinWrite.value)
                closeHandle(stdoutRead.value)
                closeHandle(stderrRead.value)
                throw AgentProcessException(
                    "Failed to start process: ${command.joinToString(" ")}",
                )
            }

            CloseHandle(processInfo.hThread)

            val handle = WindowsProcessHandle(processInfo.hProcess, processInfo.dwProcessId)
            val stdin = WindowsWriteChannel(stdinWrite.value)
            val stdout = WindowsReadChannel(stdoutRead.value)
            val stderr = WindowsReadChannel(stderrRead.value)
            stderr.drainToNull()
            NativeTextAgentProcess(handle, stdin, stdout)
        }
    }

    private val TRUE: BOOL
        get() = 1

    private val HANDLE_FLAG_INHERIT: DWORD
        get() = 1u

    private fun closeHandle(handle: HANDLE?) {
        if (handle != null) {
            CloseHandle(handle)
        }
    }

    private fun kotlinx.cinterop.MemScope.toCommandLineBuffer(commandLine: String): CPointer<ByteVar> {
        val bytes = commandLine.encodeToByteArray()
        val buffer = ByteArray(bytes.size + 1)
        bytes.copyInto(buffer)
        return buffer.toCValues().getPointer(this)
    }

    private fun kotlinx.cinterop.MemScope.buildEnvironmentBuffer(environment: Map<String, String>): CPointer<ByteVar>? {
        if (environment.isEmpty()) {
            return null
        }
        val entries = environment.entries.sortedBy { it.key }
        val block = entries.joinToString("\u0000") { entry -> "${entry.key}=${entry.value}" } + "\u0000"
        val bytes = block.encodeToByteArray()
        val buffer = ByteArray(bytes.size)
        bytes.copyInto(buffer)
        return buffer.toCValues().getPointer(this)
    }

    internal fun quoteWindowsCommandLine(command: List<String>): String {
        return command.joinToString(" ") { arg ->
            if (arg.isEmpty()) return@joinToString "\"\""
            if (arg.all { it !in setOf(' ', '\t', '"', '\'') }) return@joinToString arg
            buildString {
                append('"')
                var backslashes = 0
                for (c in arg) {
                    when (c) {
                        '\\' -> backslashes++
                        '"' -> {
                            append("\\".repeat(backslashes * 2 + 1))
                            append('"')
                            backslashes = 0
                        }
                        else -> {
                            append("\\".repeat(backslashes))
                            append(c)
                            backslashes = 0
                        }
                    }
                }
                append("\\".repeat(backslashes * 2))
                append('"')
            }
        }
    }
}
