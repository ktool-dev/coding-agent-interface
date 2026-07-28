package dev.ktool.codingagent.pi

import dev.ktool.codingagent.AgentDistribution
import dev.ktool.codingagent.AgentInstallation
import dev.ktool.codingagent.TextAgentProcess

/**
 * Manages installing and starting a specific version of the Pi coding agent CLI.
 *
 * Pi is distributed via npm as `@earendil-works/pi-coding-agent`. This manager installs the
 * requested version locally under [installDir] using npm and returns a [PiInstallation] that
 * points to the `pi` binary in the npm `.bin` directory.
 *
 * @property version The Pi version, with or without the leading "v".
 * @property installDir The directory used to store installed versions.
 * @property npmExecutable The npm executable used for installation.
 */
class Pi(
    version: String,
    installDir: String = defaultInstallDir(),
    val npmExecutable: String = "npm",
) : AgentDistribution<TextAgentProcess>(version, installDir) {

    /**
     * Installs the requested Pi version if it is not already present.
     *
     * @return The installation details, including the path to the executable.
     * @throws PiDownloadException if the installation fails.
     */
    override suspend fun install(): PiInstallation {
        return installPi(version, installDir, npmExecutable)
    }

    /**
     * Starts the given Pi installation.
     *
     * @param installation The installation to start.
     * @param args Arguments to pass to the Pi executable.
     * @return A handle to the running process.
     */
    override fun start(installation: PiInstallation, args: List<String>): PiProcess {
        return defaultPiProcessFactory().start(listOf(installation.binaryPath) + args)
    }
}
