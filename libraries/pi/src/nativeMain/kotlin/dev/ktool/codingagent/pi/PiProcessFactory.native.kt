package dev.ktool.codingagent.pi

import dev.ktool.codingagent.defaultTextAgentProcessFactory

/**
 * Returns a platform-specific [PiProcessFactory].
 *
 * Native process integration is not yet implemented. The factory throws a
 * [PiProcessException] when asked to start a process on native targets.
 */
internal actual fun defaultPiProcessFactory(): PiProcessFactory = defaultTextAgentProcessFactory()
