package dev.ktool.codingagent.opencode

/**
 * Downloads a file from [url] to [destination].
 */
internal expect suspend fun downloadFile(url: String, destination: String)

/**
 * Extracts a tar.gz archive located at [archive] into the directory [destination].
 */
internal expect suspend fun extractTarGz(archive: String, destination: String)

/**
 * Makes the file at [path] executable.
 */
internal expect fun makeExecutable(path: String)

/**
 * Locates the OpenCode binary inside an extracted distribution directory.
 *
 * @return The absolute path to the binary.
 * @throws OpenCodeDownloadException if no binary is found.
 */
internal expect suspend fun findBinary(extractDir: String): String

/**
 * Starts an OpenCode binary process.
 *
 * @param binaryPath The absolute path to the executable.
 * @param args Arguments to pass to the executable.
 * @param environment Additional environment variables to set for the process.
 * @return A handle to the running process.
 */
internal expect fun startProcess(
    binaryPath: String,
    args: List<String>,
    environment: Map<String, String> = emptyMap(),
): OpenCodeProcess
