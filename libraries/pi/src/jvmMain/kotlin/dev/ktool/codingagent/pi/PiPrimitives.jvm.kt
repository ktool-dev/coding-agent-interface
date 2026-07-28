package dev.ktool.codingagent.pi

import dev.ktool.codingagent.AgentInstallation
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal actual suspend fun installPi(
    version: String,
    installDir: String,
    npmExecutable: String,
): AgentInstallation = withContext(Dispatchers.IO) {
    val normalizedVersion = normalizeVersion(version)
    val platform = detectPiPlatform()
    val versionDir = File(installDir, normalizedVersion)
    val binary = File(versionDir, "node_modules/.bin/${platform.binaryName}")

    if (binary.exists()) {
        return@withContext AgentInstallation(normalizedVersion, binary.absolutePath)
    }

    versionDir.mkdirs()

    val process = ProcessBuilder(
        npmExecutable,
        "install",
        "--ignore-scripts",
        "--prefix",
        versionDir.absolutePath,
        npmPackage(version),
    )
        .inheritIO()
        .start()

    val exitCode = process.waitFor()
    if (exitCode != 0) {
        throw PiDownloadException("Failed to install Pi $version with npm (exit code $exitCode)")
    }

    val binaryPath = findPiBinary(installDir, normalizedVersion, platform)
    AgentInstallation(normalizedVersion, binaryPath)
}

internal actual fun findPiBinary(
    installDir: String,
    version: String,
    platform: PiPlatform,
): String {
    val binary = File(installDir, "$version/node_modules/.bin/${platform.binaryName}")
    if (!binary.exists()) {
        throw PiDownloadException("No Pi binary found at ${binary.absolutePath}")
    }
    return binary.absolutePath
}
