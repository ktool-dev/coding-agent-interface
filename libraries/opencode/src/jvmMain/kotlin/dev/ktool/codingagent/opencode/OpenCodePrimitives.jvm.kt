package dev.ktool.codingagent.opencode

import dev.ktool.codingagent.JvmAgentProcess
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

internal actual suspend fun downloadFile(url: String, destination: String) {
    withContext(Dispatchers.IO) {
        val destinationFile = File(destination)
        destinationFile.parentFile?.mkdirs() ?: throw OpenCodeDownloadException("Invalid destination: $destination")

        val client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build()
        val request = HttpRequest.newBuilder()
            .uri(URI.create(url))
            .GET()
            .build()

        val response = client.send(request, HttpResponse.BodyHandlers.ofByteArray())
        if (response.statusCode() != 200) {
            throw OpenCodeDownloadException("Failed to download $url: HTTP ${response.statusCode()}")
        }
        destinationFile.writeBytes(response.body())
    }
}

internal actual suspend fun extractTarGz(archive: String, destination: String) {
    withContext(Dispatchers.IO) {
        val destinationDir = File(destination)
        destinationDir.mkdirs()

        val process = ProcessBuilder("tar", "-xzf", archive, "-C", destination)
            .inheritIO()
            .start()
        val exitCode = process.waitFor()
        if (exitCode != 0) {
            throw OpenCodeDownloadException("Failed to extract $archive: exit code $exitCode")
        }
    }
}

internal actual fun makeExecutable(path: String) {
    File(path).setExecutable(true)
}

internal actual suspend fun findBinary(extractDir: String): String {
    val candidates = File(extractDir).walkTopDown()
        .filter { it.isFile && it.name == "opencode" }
        .toList()

    if (candidates.isEmpty()) {
        throw OpenCodeDownloadException("No opencode binary found in $extractDir")
    }

    return candidates.first().absolutePath
}

internal actual fun startProcess(
    binaryPath: String,
    args: List<String>,
    environment: Map<String, String>,
): OpenCodeProcess {
    return try {
        val processBuilder = ProcessBuilder(listOf(binaryPath) + args)
        if (environment.isNotEmpty()) {
            processBuilder.environment().putAll(environment)
        }
        JvmAgentProcess(processBuilder.start())
    } catch (e: Exception) {
        throw OpenCodeProcessException("Failed to start process: $binaryPath ${args.joinToString(" ")}", e)
    }
}
