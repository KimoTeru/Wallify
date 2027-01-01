package org.kimoteru.wallify.core.designsystem.ui.pull_to_refresh

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class RefreshRequestsTest {

    private val time = TestTimeSource()
    private val refreshRequests = RefreshRequests(time)

    @Test
    fun requestReachesActiveCollector() = runTest {
        var received = 0
        backgroundScope.launch { refreshRequests.requests.collect { received++ } }
        runCurrent()

        refreshRequests.request()
        runCurrent()

        assertEquals(1, received)
    }

    @Test
    fun requestWithoutCollectorIsDropped() = runTest {
        var received = 0

        refreshRequests.request()
        backgroundScope.launch { refreshRequests.requests.collect { received++ } }
        runCurrent()

        assertEquals(0, received)
    }

    @Test
    fun requestNobodyHeardDoesNotSilenceTheNextOne() = runTest {
        var received = 0
        refreshRequests.request()

        backgroundScope.launch { refreshRequests.requests.collect { received++ } }
        runCurrent()
        refreshRequests.request()
        runCurrent()

        assertEquals(1, received)
    }

    /** The limit of the backend is 50 requests an hour, and a held key repeats itself tens of times in a second. */
    @Test
    fun heldKeyAsksOnce() = runTest {
        var received = 0
        backgroundScope.launch { refreshRequests.requests.collect { received++ } }
        runCurrent()

        repeat(100) {
            refreshRequests.request()
            runCurrent()
            time += 50.milliseconds
        }
        assertEquals(1, received)

        time += 1.seconds
        refreshRequests.request()
        runCurrent()
        assertEquals(2, received)
    }

    /** The function of the library with this name is experimental, the one of its scheduler is stable. */
    private fun TestScope.runCurrent() = testScheduler.runCurrent()
}