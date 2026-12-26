package org.kimoteru.wallify.core.network.monitor

import android.app.Application
import android.content.pm.ApplicationInfo
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.kimoteru.wallify.core.network.config.AndroidAppBuild
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowNetworkCapabilities

/** The system tells of its network here the way a phone does: through the callback the monitor has registered. */
@RunWith(RobolectricTestRunner::class)
class AndroidNetworkMonitorTest {

    private val context: Application = RuntimeEnvironment.getApplication()
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)
    private val network = checkNotNull(connectivity.activeNetwork)
    private val monitor = AndroidNetworkMonitor(context)

    @Test
    fun networkIsFollowedOnlyBetweenTheStartAndTheStop() {
        assertTrue(callbacks().isEmpty())

        monitor.start()
        monitor.start()
        assertEquals(1, callbacks().size)

        monitor.stop()
        monitor.stop()
        assertTrue(callbacks().isEmpty())
    }

    /** Wi-Fi of a hotel is connected before it lets anyone through: the system has not validated it yet. */
    @Test
    fun onlyAValidatedNetworkIsOnline() {
        monitor.start()

        tell(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        assertFalse(monitor.isOnline.value)

        tell(NetworkCapabilities.NET_CAPABILITY_INTERNET, NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        assertTrue(monitor.isOnline.value)

        callbacks().forEach { callback -> callback.onLost(network) }
        assertFalse(monitor.isOnline.value)
    }

    @Test
    fun buildIsADebugOneWhenTheSystemSaysSo() {
        context.applicationInfo.flags = ApplicationInfo.FLAG_DEBUGGABLE
        assertTrue(AndroidAppBuild(context).isDebug)

        context.applicationInfo.flags = 0
        assertFalse(AndroidAppBuild(context).isDebug)
    }

    private fun tell(vararg capabilities: Int) {
        val told = ShadowNetworkCapabilities.newInstance()
        capabilities.forEach(shadowOf(told)::addCapability)

        callbacks().forEach { callback -> callback.onCapabilitiesChanged(network, told) }
    }

    private fun callbacks() = shadowOf(connectivity).networkCallbacks
}