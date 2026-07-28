package dev.ktool.codingagent.opencode

import dev.ktool.codingagent.AgentPlatform
import dev.ktool.codingagent.agentHomeDir
import dev.ktool.codingagent.detectAgentPlatform

/**
 * Identifies the operating system and CPU architecture used to select the correct
 * OpenCode distribution asset.
 */
internal typealias OpenCodePlatform = AgentPlatform

/**
 * Detects the current operating system and CPU architecture.
 */
internal fun detectOpenCodePlatform(): OpenCodePlatform = detectAgentPlatform()

/**
 * Returns the default directory used to store downloaded OpenCode versions.
 */
internal fun defaultInstallDir(): String = "${agentHomeDir()}/.opencode/versions"

/**
 * Normalizes a version string so it always starts with "v".
 */
internal fun normalizeVersion(version: String): String {
    return if (version.startsWith("v")) version else "v$version"
}

/**
 * Builds the download URL for an OpenCode release asset.
 *
 * @param version The OpenCode version, with or without the leading "v".
 * @param baseUrl The base URL for release assets.
 * @param platform The platform to download for.
 */
internal fun assetUrl(version: String, baseUrl: String, platform: OpenCodePlatform): String {
    val normalizedVersion = normalizeVersion(version)
    val assetName = "opencode-${platform.os}-${platform.arch}.tar.gz"
    return "$baseUrl/$normalizedVersion/$assetName"
}

/**
 * Throws when the current platform is not supported by OpenCode releases.
 */
internal fun requireSupportedPlatform(platform: OpenCodePlatform) {
    if (platform.os !in setOf(AgentPlatform.OS_MAC, AgentPlatform.OS_LINUX)) {
        throw OpenCodeDownloadException(
            "OpenCode binaries are only available for macOS and Linux, detected: ${platform.os}-${platform.arch}"
        )
    }
    if (platform.arch !in setOf(AgentPlatform.ARCH_X86_64, AgentPlatform.ARCH_ARM64)) {
        throw OpenCodeDownloadException(
            "OpenCode binaries are only available for x86_64 and arm64, detected: ${platform.os}-${platform.arch}"
        )
    }
}
