package dev.ktool.codingagent

/**
 * Creates an [AgentProcess] for a given command line.
 *
 * @param P The concrete process type returned by this factory.
 */
fun interface AgentProcessFactory<P : AgentProcess> {

    /**
     * Starts the command and returns a process handle.
     *
     * @param command The executable and its arguments.
     * @return A handle to the running process.
     * @throws AgentProcessException if the process cannot be started.
     */
    fun start(command: List<String>): P

    /**
     * Starts the command with additional environment variables and returns a process handle.
     *
     * The default implementation ignores [environment]. Factories that support environment
     * variables should override this method.
     *
     * @param command The executable and its arguments.
     * @param environment Additional environment variables to set for the process.
     * @return A handle to the running process.
     * @throws AgentProcessException if the process cannot be started.
     */
    fun start(command: List<String>, environment: Map<String, String>): P = start(command)
}

/**
 * Returns a platform-specific [AgentProcessFactory] for plain agent processes.
 */
public expect fun defaultAgentProcessFactory(): AgentProcessFactory<AgentProcess>

/**
 * Returns a platform-specific [AgentProcessFactory] for text-based agent processes.
 */
public expect fun defaultTextAgentProcessFactory(): AgentProcessFactory<TextAgentProcess>
