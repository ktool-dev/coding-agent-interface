package dev.ktool.codingagent.pi

import dev.ktool.codingagent.defaultTextAgentProcessFactory

/**
 * Returns a platform-specific [PiProcessFactory].
 */
internal actual fun defaultPiProcessFactory(): PiProcessFactory = defaultTextAgentProcessFactory()
