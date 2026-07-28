package dev.ktool.codingagent

/**
 * Handle to a running agent process that communicates over stdin/stdout.
 */
interface TextAgentProcess : AgentProcess {

    /**
     * Writes a single line (without the trailing newline) to the process stdin,
     * appending a newline and flushing.
     */
    suspend fun writeLine(line: String)

    /**
     * Reads a single line from the process stdout, or `null` on EOF.
     */
    suspend fun readLine(): String?
}
