@file:OptIn(ExperimentalNativeApi::class)

package dev.ktool.codingagent.opencode

import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.OsFamily
import kotlin.native.Platform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

internal actual suspend fun downloadFile(url: String, destination: String) {
    if (Platform.osFamily == OsFamily.WINDOWS) {
        throw OpenCodeDownloadException("Windows is not supported by OpenCode releases")
    }

    withContext(Dispatchers.Default) {
        mkdirParents(destination.substringBeforeLast("/", ""))

        val process = defaultAgentProcessFactory().start(
            listOf("curl", "-L", "--fail", "-o", destination, url),
        )
        while (process.isRunning) {
            delay(50)
        }
        if (process.exitCode != 0) {
            throw OpenCodeDownloadException("Failed to download $url (exit code ${process.exitCode})")
        }
    }
}

internal actual suspend fun extractTarGz(archive: String, destination: String) {
    if (Platform.osFamily == OsFamily.WINDOWS) {
        throw OpenCodeDownloadException("Windows is not supported by OpenCode releases")
    }

    withContext(Dispatchers.Default) {
        mkdirParents(destination)

        val process = defaultAgentProcessFactory().start(listOf("tar", "-xzf", archive, "-C", destination))
        while (process.isRunning) {
            delay(50)
        }
        if (process.exitCode != 0) {
            throw OpenCodeDownloadException("Failed to extract $archive (exit code ${process.exitCode})")
        }
    }
}

internal actual fun makeExecutable(path: String) {
    if (Platform.osFamily == OsFamily.WINDOWS) {
        // Windows executables do not require an executable permission bit.
        return
    }

    runBlocking(Dispatchers.Default) {
        val process = defaultAgentProcessFactory().start(listOf("chmod", "+x", path))
        while (process.isRunning) {
            delay(50)
        }
        if (process.exitCode != 0) {
            throw OpenCodeDownloadException("Failed to make $path executable")
        }
    }
}

internal actual suspend fun findBinary(extractDir: String): String {
    if (Platform.osFamily == OsFamily.WINDOWS) {
        throw OpenCodeDownloadException("Windows is not supported by OpenCode releases")
    }

    return withContext(Dispatchers.Default) {
        val process = defaultTextAgentProcessFactory().start(
            listOf("find", extractDir, "-maxdepth", "2", "-type", "f", "-name", "opencode"),
        )
        val candidates = mutableListOf<String>()
        while (process.isRunning || candidates.isEmpty()) {
            val line = process.readLine()
            if (line != null) {
                candidates.add(line)
            } else if (!process.isRunning) {
                break
            }
        }
        process.stop()

        if (candidates.isEmpty()) {
            throw OpenCodeDownloadException("No opencode binary found in $extractDir")
        }
        candidates.first()
    }
}

private suspend fun mkdirParents(path: String) {
    if (path.isEmpty()) return
    val parent = path.substringBeforeLast("/", "")
    if (parent.isNotEmpty() && parent != path) {
        mkdirParents(parent)
    }

    val process = defaultAgentProcessFactory().start(listOf("mkdir", "-p", path))
    while (process.isRunning) {
        delay(10)
    }
    if (process.exitCode != 0) {
        throw OpenCodeDownloadException("Failed to create directory $path")
    }
}

private fun defaultAgentProcessFactory() = dev.ktool.codingagent.defaultAgentProcessFactory()

private fun defaultTextAgentProcessFactory() = dev.ktool.codingagent.defaultTextAgentProcessFactory()
