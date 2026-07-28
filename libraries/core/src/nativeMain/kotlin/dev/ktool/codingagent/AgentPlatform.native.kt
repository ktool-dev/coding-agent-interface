@file:OptIn(ExperimentalNativeApi::class, ExperimentalForeignApi::class)

package dev.ktool.codingagent

import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.CpuArchitecture
import kotlin.native.OsFamily
import kotlin.native.Platform
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString

public actual fun detectAgentPlatform(): AgentPlatform {
    val os = when (Platform.osFamily) {
        OsFamily.MACOSX -> AgentPlatform.OS_MAC
        OsFamily.LINUX -> AgentPlatform.OS_LINUX
        OsFamily.WINDOWS -> AgentPlatform.OS_WINDOWS
        else -> AgentPlatform.OS_UNKNOWN
    }
    val arch = when (Platform.cpuArchitecture) {
        CpuArchitecture.ARM64 -> AgentPlatform.ARCH_ARM64
        CpuArchitecture.X64 -> AgentPlatform.ARCH_X86_64
        else -> Platform.cpuArchitecture.name.lowercase()
    }
    return AgentPlatform(os, arch)
}

public actual fun agentHomeDir(): String {
    return when (Platform.osFamily) {
        OsFamily.WINDOWS -> platform.posix.getenv("USERPROFILE")?.toKString()
        else -> null
    } ?: platform.posix.getenv("HOME")?.toKString() ?: ""
}
