package dev.ktool.codingagent.process

import dev.ktool.codingagent.TextAgentProcess
import dev.ktool.codingagent.defaultAgentProcessFactory
import dev.ktool.codingagent.defaultTextAgentProcessFactory
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.OsFamily
import kotlin.native.Platform
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.delay

@OptIn(ExperimentalNativeApi::class)
class NativeProcessSpec {

    @Test
    fun should_capture_stdout_line_by_line() = asyncTest {
        if (skipOnWindows()) return@asyncTest

        val process = defaultTextAgentProcessFactory().start(listOf("echo", "hello"))
        val line = process.readLine()
        assertEquals("hello", line)
        assertTrue(process.stop())
    }

    @Test
    fun should_write_to_stdin_and_read_back() = asyncTest {
        if (skipOnWindows()) return@asyncTest

        val process = defaultTextAgentProcessFactory().start(listOf("cat"))
        process.writeLine("hello")
        val line = process.readLine()
        assertEquals("hello", line)
        assertTrue(process.stop())
    }

    @Test
    fun should_report_running_and_exit_code() = asyncTest {
        if (skipOnWindows()) return@asyncTest

        val process = defaultAgentProcessFactory().start(listOf("sleep", "1"))
        assertTrue(process.isRunning)
        while (process.isRunning) {
            delay(50)
        }
        assertFalse(process.isRunning)
        assertEquals(0, process.exitCode)
    }

    @Test
    fun should_terminate_a_running_process() = asyncTest {
        if (skipOnWindows()) return@asyncTest

        val process = defaultAgentProcessFactory().start(listOf("sleep", "30"))
        assertTrue(process.isRunning)
        assertTrue(process.stop())
        assertFalse(process.isRunning)
        assertNotNull(process.exitCode)
    }

    @Test
    fun should_report_non_zero_exit_code() = asyncTest {
        if (skipOnWindows()) return@asyncTest

        val process = defaultAgentProcessFactory().start(listOf("sh", "-c", "exit 42"))
        while (process.isRunning) {
            delay(50)
        }
        assertEquals(42, process.exitCode)
    }

    private fun skipOnWindows(): Boolean {
        return Platform.osFamily == OsFamily.WINDOWS
    }

    private fun asyncTest(block: suspend kotlinx.coroutines.CoroutineScope.() -> Unit) =
        kotlinx.coroutines.runBlocking(block = block)
}
