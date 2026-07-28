package dev.ktool.codingagent.opencode

import dev.ktool.codingagent.AgentDistribution
import dev.ktool.codingagent.AgentInstallation
import dev.ktool.codingagent.AgentProcess

/**
 * Manages downloading and starting a specific version of OpenCode.
 *
 * @property version The OpenCode version, with or without the leading "v".
 * @property installDir The directory used to store downloaded versions.
 * @property baseUrl The base URL for OpenCode release assets.
 */
class OpenCode(
    version: String,
    installDir: String = defaultInstallDir(),
    val baseUrl: String = "https://github.com/opencode-ai/opencode/releases/download",
) : AgentDistribution<AgentProcess>(version, installDir) {

    /**
     * Installs the OpenCode distribution for this version if it is not already present.
     *
     * @return The installation details, including the path to the executable.
     * @throws OpenCodeDownloadException if the download or extraction fails.
     */
    override suspend fun install(): OpenCodeInstallation {
        val platform = detectOpenCodePlatform()
        requireSupportedPlatform(platform)

        val normalizedVersion = normalizeVersion(version)
        val extractDir = "$installDir/$normalizedVersion/extracted"

        runCatching { findBinary(extractDir) }
            .getOrNull()
            ?.let { return OpenCodeInstallation(version, it) }

        val url = assetUrl(version, baseUrl, platform)
        val archive = "$installDir/$normalizedVersion/opencode-${platform.os}-${platform.arch}.tar.gz"

        downloadFile(url, archive)
        extractTarGz(archive, extractDir)
        val binaryPath = findBinary(extractDir)
        makeExecutable(binaryPath)

        return OpenCodeInstallation(version, binaryPath)
    }

    /**
     * Starts the given OpenCode installation.
     *
     * @param installation The installation to start.
     * @param args Arguments to pass to the OpenCode executable.
     * @return A handle to the running process.
     */
    override fun start(installation: OpenCodeInstallation, args: List<String>): OpenCodeProcess {
        return startProcess(installation.binaryPath, args)
    }

    /**
     * Starts the given OpenCode installation with additional environment variables.
     *
     * This is typically used to pass LLM provider API keys to the OpenCode process,
     * for example `OPENAI_API_KEY` or `ANTHROPIC_API_KEY`.
     *
     * @param installation The installation to start.
     * @param args Arguments to pass to the OpenCode executable.
     * @param environment Additional environment variables to set for the process.
     * @return A handle to the running process.
     */
    fun start(
        installation: OpenCodeInstallation,
        args: List<String>,
        environment: Map<String, String>,
    ): OpenCodeProcess {
        return startProcess(installation.binaryPath, args, environment)
    }

    /**
     * Installs (if necessary) and starts the OpenCode version with additional environment variables.
     *
     * @param args Arguments to pass to the OpenCode executable.
     * @param environment Additional environment variables to set for the process.
     * @return A handle to the running process.
     */
    suspend fun run(
        args: List<String>,
        environment: Map<String, String>,
    ): OpenCodeProcess {
        val installation = install()
        return start(installation, args, environment)
    }
}
