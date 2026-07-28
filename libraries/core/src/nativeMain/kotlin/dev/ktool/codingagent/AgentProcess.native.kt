package dev.ktool.codingagent

import dev.ktool.codingagent.process.ProcessLauncher

public actual fun defaultAgentProcessFactory(): AgentProcessFactory<AgentProcess> =
    object : AgentProcessFactory<AgentProcess> {
        override fun start(command: List<String>): AgentProcess =
            ProcessLauncher.start(command, captureText = false)
        override fun start(command: List<String>, environment: Map<String, String>): AgentProcess =
            ProcessLauncher.start(command, captureText = false, environment = environment)
    }

public actual fun defaultTextAgentProcessFactory(): AgentProcessFactory<TextAgentProcess> =
    object : AgentProcessFactory<TextAgentProcess> {
        override fun start(command: List<String>): TextAgentProcess =
            ProcessLauncher.start(command, captureText = true) as TextAgentProcess
        override fun start(command: List<String>, environment: Map<String, String>): TextAgentProcess =
            ProcessLauncher.start(command, captureText = true, environment = environment) as TextAgentProcess
    }
