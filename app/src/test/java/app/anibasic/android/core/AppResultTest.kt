package app.anibasic.android.core

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class AppResultTest {

    @Test
    fun `runSuspendCatching returns success value`() = runTest {
        val result = runSuspendCatching { "value" }
        assertEquals("value", result.getOrThrow())
    }

    @Test
    fun `runSuspendCatching captures regular failures`() = runTest {
        val error = IllegalStateException("boom")
        val result = runSuspendCatching { throw error }
        assertTrue(result.isFailure)
        assertSame(error, result.exceptionOrNull())
    }

    @Test(expected = CancellationException::class)
    fun `runSuspendCatching rethrows coroutine cancellation`() = runTest {
        runSuspendCatching { throw CancellationException("cancelled") }
    }
}
