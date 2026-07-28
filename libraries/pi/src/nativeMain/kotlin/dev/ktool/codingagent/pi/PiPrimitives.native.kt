@file:OptIn(ExperimentalNativeApi::class)

package dev.ktool.codingagent.pi

import dev.ktool.codingagent.AgentInstallation
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.OsFamily
import kotlin.native.Platform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

internal actual suspend fun installPi(
    version: String,
    installDir: String,
    npmExecutable: String,
): AgentInstallation = withContext(Dispatchers.Default) {
    if (Platform.osFamily == OsFamily.WINDOWS) {
        throw PiDownloadException("Pi installation is not supported on Windows")
    }

    val normalizedVersion = normalizeVersion(version)
    val platform = detectPiPlatform()
    val versionDir = "$installDir/$normalizedVersion"
    val binary = "$versionDir/node_modules/.bin/${platform.binaryName}"

    if (fileExists(binary)) {
        return@withContext AgentInstallation(normalizedVersion, binary)
    }

    mkdirParents(versionDir)

    val process = defaultAgentProcessFactory().start(
        listOf(
            npmExecutable,
            "install",
            "--ignore-scripts",
            "--prefix",
            versionDir,
            npmPackage(version),
        ),
    )
    while (process.isRunning) {
        delay(50)
    }
    if (process.exitCode != 0) {
        throw PiDownloadException("Failed to install Pi $version with npm (exit code ${process.exitCode})")
    }

    val binaryPath = findPiBinary(installDir, normalizedVersion, platform)
    AgentInstallation(normalizedVersion, binaryPath)
}

internal actual fun findPiBinary(
    installDir: String,
    version: String,
    platform: PiPlatform,
): String {
    if (Platform.osFamily == OsFamily.WINDOWS) {
        throw PiDownloadException("Pi binary lookup is not supported on Windows")
    }

    val binary = "$installDir/$version/node_modules/.bin/${platform.binaryName}"
    if (!fileExists(binary)) {
        throw PiDownloadException("No Pi binary found at $binary")
    }
    return binary
}

private fun fileExists(path: String): Boolean {
    val process = defaultAgentProcessFactory().start(listOf("test", "-f", path))
    return kotlinx.coroutines.runBlocking(Dispatchers.Default) {
        while (process.isRunning) {
            delay(10)
        }
        process.exitCode == 0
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
        throw PiDownloadException("Failed to create directory $path")
    }
}

private fun defaultAgentProcessFactory() = dev.ktool.codingagent.defaultAgentProcessFactory()
