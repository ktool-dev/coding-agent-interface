package dev.ktool.codingagent

/**
 * Identifies the operating system and CPU architecture of the current host.
 *
 * @property os The operating system identifier (e.g. "mac", "linux", "windows").
 * @property arch The CPU architecture identifier (e.g. "x86_64", "arm64").
 */
data class AgentPlatform(
    val os: String,
    val arch: String,
) {
    val isWindows: Boolean get() = os == OS_WINDOWS
    val isMac: Boolean get() = os == OS_MAC
    val isLinux: Boolean get() = os == OS_LINUX

    companion object {
        const val OS_MAC = "mac"
        const val OS_LINUX = "linux"
        const val OS_WINDOWS = "windows"
        const val OS_UNKNOWN = "unknown"

        const val ARCH_X86_64 = "x86_64"
        const val ARCH_ARM64 = "arm64"
    }
}

/**
 * Detects the current operating system and CPU architecture.
 */
public expect fun detectAgentPlatform(): AgentPlatform

/**
 * Returns the user's home directory, or an empty string if it cannot be determined.
 */
public expect fun agentHomeDir(): String
