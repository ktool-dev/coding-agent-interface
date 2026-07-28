package dev.ktool.codingagent.pi

import dev.ktool.codingagent.AgentPlatform
import dev.ktool.codingagent.agentHomeDir
import dev.ktool.codingagent.detectAgentPlatform

/**
 * Identifies the operating system used to locate the correct Pi binary name.
 */
internal typealias PiPlatform = AgentPlatform

/**
 * Detects the current operating system.
 */
internal fun detectPiPlatform(): PiPlatform = detectAgentPlatform()

/**
 * Returns the default directory used to store installed Pi versions.
 */
internal fun defaultInstallDir(): String = "${agentHomeDir()}/.pi/versions"

/**
 * The binary name inside the npm `.bin` directory for this platform.
 */
internal val PiPlatform.binaryName: String
    get() = if (os == "windows") "pi.cmd" else "pi"

/**
 * Normalizes a version string so it has no leading "v".
 */
internal fun normalizeVersion(version: String): String {
    return if (version.startsWith("v")) version.substring(1) else version
}

/**
 * Builds the npm package specifier for a Pi version.
 *
 * @param version The Pi version, with or without the leading "v".
 */
internal fun npmPackage(version: String): String {
    val normalizedVersion = normalizeVersion(version)
    return "@earendil-works/pi-coding-agent@$normalizedVersion"
}
