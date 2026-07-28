@file:OptIn(ExperimentalForeignApi::class)

package dev.ktool.codingagent.process

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.refTo

/**
 * Byte-oriented read channel over a platform-specific pipe or handle.
 */
internal interface ReadChannel {

    /**
     * Reads up to [length] bytes into [buffer] starting at [offset].
     *
     * @return the number of bytes read, or `-1` on EOF/error.
     */
    suspend fun read(buffer: ByteArray, offset: Int, length: Int): Int

    /**
     * Reads a single line from the channel, or `null` on EOF.
     */
    suspend fun readLine(): String?

    /**
     * Closes the channel.
     */
    suspend fun close()
}

/**
 * Byte-oriented write channel over a platform-specific pipe or handle.
 */
internal interface WriteChannel {

    /**
     * Writes [length] bytes from [buffer] starting at [offset].
     */
    suspend fun write(buffer: ByteArray, offset: Int, length: Int)

    /**
     * Flushes any buffered data.
     */
    suspend fun flush()

    /**
     * Closes the channel.
     */
    suspend fun close()
}

/**
 * Writes the UTF-8 bytes of [text] to this channel.
 */
internal suspend fun WriteChannel.writeStringUtf8(text: String) {
    val bytes = text.encodeToByteArray()
    write(bytes, 0, bytes.size)
}

/**
 * Writes a single byte to this channel.
 */
internal suspend fun WriteChannel.writeByte(byte: Byte) {
    val buffer = byteArrayOf(byte)
    write(buffer, 0, 1)
}

/**
 * Base implementation of [ReadChannel] that buffers bytes and decodes lines.
 */
internal abstract class BufferedReadChannel : ReadChannel {

    private val buffer = ByteArray(8192)
    private var lineBuffer = StringBuilder()

    final override suspend fun readLine(): String? {
        while (true) {
            val newlineIndex = lineBuffer.indexOf('\n')
            if (newlineIndex >= 0) {
                val line = lineBuffer.substring(0, newlineIndex)
                lineBuffer.deleteRange(0, newlineIndex + 1)
                return line.removeSuffix("\r")
            }

            val bytesRead = read(buffer, 0, buffer.size)
            if (bytesRead < 0) {
                return if (lineBuffer.isNotEmpty()) {
                    val line = lineBuffer.toString().removeSuffix("\r")
                    lineBuffer.clear()
                    line
                } else {
                    null
                }
            }

            if (bytesRead > 0) {
                lineBuffer.append(buffer.decodeToString(0, bytesRead))
            }
        }
    }
}
