package org.kimoteru.wallify.core.network.monitor

import kotlin.test.Test
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers

class JvmNetworkMonitorTest {

    /** Its dispatcher never runs anything here, so the backend is not asked. */
    @Test
    fun computerIsOnlineUntilTheFirstCheckSaysOtherwise() {
        val monitor = JvmNetworkMonitor(StoppedDispatchers(StandardTestDispatcher(TestCoroutineScheduler())))

        monitor.start()
        assertTrue(monitor.isOnline.value)

        monitor.stop()
        assertTrue(monitor.isOnline.value)
    }

    private class StoppedDispatchers(dispatcher: CoroutineDispatcher) : AppDispatchers {
        override val io = dispatcher
        override val main = dispatcher
        override val default = dispatcher
        override val unconfined = dispatcher
    }
}