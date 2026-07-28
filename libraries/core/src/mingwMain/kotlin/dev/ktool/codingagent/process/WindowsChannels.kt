@file:OptIn(ExperimentalForeignApi::class, kotlinx.coroutines.DelicateCoroutinesApi::class)

package dev.ktool.codingagent.process

import dev.ktool.codingagent.AgentProcessException
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import platform.windows.BOOL
import platform.windows.CloseHandle
import platform.windows.DWORD
import platform.windows.DWORDVar
import platform.windows.FALSE
import platform.windows.HANDLE
import platform.windows.ReadFile
import platform.windows.WriteFile

/**
 * Windows read channel backed by a pipe handle.
 */
internal class WindowsReadChannel(
    private val handle: HANDLE?,
) : BufferedReadChannel() {

    override suspend fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        return withContext(Dispatchers.Default) {
            memScoped {
                val readBytes = alloc<DWORDVar>()
                val result = buffer.usePinned { pinned ->
                    ReadFile(
                        handle,
                        pinned.addressOf(offset),
                        length.convert(),
                        readBytes.ptr,
                        null,
                    )
                }
                if (result == FALSE || readBytes.value == 0u) {
                    if (result == FALSE) -1 else 0
                } else {
                    readBytes.value.toInt()
                }
            }
        }
    }

    override suspend fun close() {
        withContext(Dispatchers.Default) {
            closeHandle()
        }
    }

    /**
     * Starts a background coroutine that discards everything written to this pipe.
     */
    fun drainToNull() {
        GlobalScope.launch(Dispatchers.Default) {
            val buffer = ByteArray(8192)
            try {
                while (true) {
                    val read = memScoped {
                        val readBytes = alloc<DWORDVar>()
                        val result = buffer.usePinned { pinned ->
                            ReadFile(
                                handle,
                                pinned.addressOf(0),
                                buffer.size.convert(),
                                readBytes.ptr,
                                null,
                            )
                        }
                        if (result == FALSE) -1 else readBytes.value.toInt()
                    }
                    if (read <= 0) break
                }
            } finally {
                closeHandle()
            }
        }
    }

    private fun closeHandle() {
        val h = handle ?: return
        CloseHandle(h)
    }
}

/**
 * Windows write channel backed by a pipe handle.
 */
internal class WindowsWriteChannel(
    private val handle: HANDLE?,
) : WriteChannel {

    override suspend fun write(buffer: ByteArray, offset: Int, length: Int) {
        withContext(Dispatchers.Default) {
            var written = 0
            while (written < length) {
                val result = memScoped {
                    val writtenBytes = alloc<DWORDVar>()
                    val success = buffer.usePinned { pinned ->
                        WriteFile(
                            handle,
                            pinned.addressOf(offset + written),
                            (length - written).convert(),
                            writtenBytes.ptr,
                            null,
                        )
                    }
                    if (success == FALSE) -1 else writtenBytes.value.toInt()
                }
                if (result < 0) {
                    throw AgentProcessException("Failed to write to process stdin")
                }
                written += result
            }
        }
    }

    override suspend fun flush() {
        // Windows file writes are unbuffered.
    }

    override suspend fun close() {
        withContext(Dispatchers.Default) {
            closeHandle()
        }
    }

    private fun closeHandle() {
        val h = handle ?: return
        CloseHandle(h)
    }
}
