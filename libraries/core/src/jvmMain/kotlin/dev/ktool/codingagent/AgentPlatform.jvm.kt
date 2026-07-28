package dev.ktool.codingagent

import java.io.File

public actual fun detectAgentPlatform(): AgentPlatform {
    val osName = System.getProperty("os.name").lowercase()
    val os = when {
        osName.contains("mac") -> AgentPlatform.OS_MAC
        osName.contains("linux") -> AgentPlatform.OS_LINUX
        osName.contains("win") -> AgentPlatform.OS_WINDOWS
        else -> AgentPlatform.OS_UNKNOWN
    }
    val archName = System.getProperty("os.arch").lowercase()
    val arch = when {
        archName == "x86_64" || archName == "amd64" -> AgentPlatform.ARCH_X86_64
        archName == "aarch64" || archName == "arm64" -> AgentPlatform.ARCH_ARM64
        else -> archName
    }
    return AgentPlatform(os, arch)
}

public actual fun agentHomeDir(): String {
    return System.getProperty("user.home")
}
