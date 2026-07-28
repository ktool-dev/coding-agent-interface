package dev.ktool.codingagent.pi

import dev.ktool.codingagent.AgentInstallation

/**
 * Installs the requested Pi version under [installDir] if it is not already present.
 *
 * @param version The Pi version, with or without the leading "v".
 * @param installDir The directory used to store installed versions.
 * @param npmExecutable The npm executable to use for installation.
 * @return The installation details, including the path to the executable.
 * @throws PiDownloadException if the installation fails.
 */
internal expect suspend fun installPi(
    version: String,
    installDir: String,
    npmExecutable: String,
): AgentInstallation

/**
 * Locates the Pi binary inside an installed npm package directory.
 *
 * @param installDir The directory used to store installed versions.
 * @param version The installed Pi version.
 * @param platform The platform used to select the binary name.
 * @return The absolute path to the executable.
 * @throws PiDownloadException if no binary is found.
 */
internal expect fun findPiBinary(
    installDir: String,
    version: String,
    platform: PiPlatform,
): String
