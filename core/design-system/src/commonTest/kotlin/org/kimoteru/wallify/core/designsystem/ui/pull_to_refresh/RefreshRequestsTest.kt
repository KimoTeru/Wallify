package org.kimoteru.wallify.core.designsystem.ui.pull_to_refresh

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

class RefreshRequestsTest {

    @Test
    fun requestReachesActiveCollector() = runTest {
        val refreshRequests = RefreshRequests()
        var received = 0
        backgroundScope.launch { refreshRequests.requests.collect { received++ } }
        runCurrent()

        refreshRequests.request()
        runCurrent()

        assertEquals(1, received)
    }

    @Test
    fun requestWithoutCollectorIsDropped() = runTest {
        val refreshRequests = RefreshRequests()
        var received = 0

        refreshRequests.request()
        backgroundScope.launch { refreshRequests.requests.collect { received++ } }
        runCurrent()

        assertEquals(0, received)
    }
}