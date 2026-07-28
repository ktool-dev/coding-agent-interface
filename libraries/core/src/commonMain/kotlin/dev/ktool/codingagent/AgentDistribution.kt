package dev.ktool.codingagent

/**
 * Manages installing and starting a specific version of an agent binary.
 *
 * @param P The process type returned by [start] and [run].
 * @property version The agent version, with or without a leading "v".
 * @property installDir The directory used to store installed versions.
 */
abstract class AgentDistribution<P : AgentProcess>(
    val version: String,
    val installDir: String,
) {

    /**
     * Installs the requested version if it is not already present.
     *
     * @return The installation details, including the path to the executable.
     * @throws AgentDownloadException if the installation fails.
     */
    abstract suspend fun install(): AgentInstallation

    /**
     * Starts the given installation.
     *
     * @param installation The installation to start.
     * @param args Arguments to pass to the executable.
     * @return A handle to the running process.
     */
    abstract fun start(installation: AgentInstallation, args: List<String> = emptyList()): P

    /**
     * Installs (if necessary) and starts the agent version.
     *
     * @param args Arguments to pass to the executable.
     * @return A handle to the running process.
     */
    suspend fun run(args: List<String> = emptyList()): P {
        val installation = install()
        return start(installation, args)
    }
}
