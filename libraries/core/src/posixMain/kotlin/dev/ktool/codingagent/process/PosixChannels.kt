@file:OptIn(ExperimentalForeignApi::class, kotlinx.coroutines.DelicateCoroutinesApi::class)

package dev.ktool.codingagent.process

import dev.ktool.codingagent.AgentProcessException
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.convert
import kotlinx.cinterop.refTo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import platform.posix.close
import platform.posix.read
import platform.posix.write

/**
 * POSIX read channel backed by a file descriptor.
 */
internal class PosixReadChannel(
    private val fd: Int,
) : BufferedReadChannel() {

    override suspend fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        return withContext(Dispatchers.Default) {
            val result = read(fd, buffer.refTo(offset), length.convert())
            if (result < 0) {
                -1
            } else {
                result.toInt()
            }
        }
    }

    override suspend fun close() {
        withContext(Dispatchers.Default) {
            close(fd)
        }
    }

    /**
     * Starts a background coroutine that discards everything written to this pipe.
     * This prevents the child from blocking when the stderr buffer fills up.
     */
    fun drainToNull() {
        GlobalScope.launch(Dispatchers.Default) {
            val buffer = ByteArray(8192)
            try {
                while (true) {
                    val read = read(fd, buffer.refTo(0), buffer.size.convert())
                    if (read <= 0) break
                }
            } finally {
                close(fd)
            }
        }
    }
}

/**
 * POSIX write channel backed by a file descriptor.
 */
internal class PosixWriteChannel(
    private val fd: Int,
) : WriteChannel {

    override suspend fun write(buffer: ByteArray, offset: Int, length: Int) {
        withContext(Dispatchers.Default) {
            var written = 0
            while (written < length) {
                val result = write(fd, buffer.refTo(offset + written), (length - written).convert())
                if (result < 0) {
                    throw AgentProcessException("Failed to write to process stdin")
                }
                written += result.toInt()
            }
        }
    }

    override suspend fun flush() {
        // File descriptor writes are unbuffered; nothing to flush.
    }

    override suspend fun close() {
        withContext(Dispatchers.Default) {
            close(fd)
        }
    }
}
