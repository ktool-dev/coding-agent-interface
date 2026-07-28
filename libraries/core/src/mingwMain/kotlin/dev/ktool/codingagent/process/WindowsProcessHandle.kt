@file:OptIn(ExperimentalForeignApi::class)

package dev.ktool.codingagent.process

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.refTo
import kotlinx.cinterop.value
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import platform.windows.CloseHandle
import platform.windows.DWORD
import platform.windows.DWORDVar
import platform.windows.FALSE
import platform.windows.GetExitCodeProcess
import platform.windows.HANDLE
import platform.windows.INFINITE
import platform.windows.STILL_ACTIVE
import platform.windows.TerminateProcess
import platform.windows.WaitForSingleObject
import kotlin.time.Duration
import kotlin.time.TimeSource

/**
 * Windows-specific process handle backed by a process handle and id.
 */
internal class WindowsProcessHandle(
    private val processHandle: HANDLE?,
    private val processId: DWORD,
) : ProcessHandle {

    private var cachedExitCode: Int? = null

    override fun isAlive(): Boolean {
        return exitCode() == null
    }

    override fun exitCode(): Int? {
        cachedExitCode?.let { return it }

        val exitCode = memScoped {
            val code = alloc<DWORDVar>()
            if (GetExitCodeProcess(processHandle, code.ptr) == FALSE) {
                -1
            } else if (code.value == STILL_ACTIVE) {
                return null
            } else {
                code.value.toInt()
            }
        }

        cachedExitCode = exitCode
        return exitCode
    }

    override suspend fun terminate(gracePeriod: Duration): Boolean {
        return withContext(Dispatchers.Default) {
            if (!isAlive()) return@withContext true

            TerminateProcess(processHandle, 1u)

            val deadline = TimeSource.Monotonic.markNow() + gracePeriod
            while (TimeSource.Monotonic.markNow() < deadline) {
                if (!isAlive()) return@withContext true
                delay(100)
            }

            true
        }.also {
            WaitForSingleObject(processHandle, INFINITE)
            closeHandle()
        }
    }

    private fun closeHandle() {
        val handle = processHandle ?: return
        CloseHandle(handle)
    }
}
