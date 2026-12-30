package org.kimoteru.wallify.core.network.monitor

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.koin.core.annotation.Singleton

/**
 * Follows the default network of the app (`registerDefaultNetworkCallback`): online is a default network that the
 * system validated, so it really reaches the internet. The capabilities come from [ConnectivityManager.NetworkCallback]
 * itself: reading them synchronously inside the callback races with the system.
 */
@Singleton
internal class AndroidNetworkMonitor(
    context: Context
) : NetworkMonitor {
    /** The system service that knows the default network. */
    private val connectivityManager =
        context.applicationContext.getSystemService(ConnectivityManager::class.java)

    override val isOnline: StateFlow<Boolean>
        field = MutableStateFlow(readOnline())

    /** Whether [callback] is registered now: registering twice or unregistering an unknown one throws. */
    private var isStarted = false

    /** Listens to the default network. */
    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            isOnline.value = capabilities.hasInternet()
        }

        override fun onLost(network: Network) {
            // A new default network, if any, follows with its own capabilities.
            isOnline.value = false
        }
    }

    @Synchronized
    override fun start() {
        if (!isStarted) {
            // The state may be stale after a pause; the callback corrects it as soon as it is registered.
            isOnline.value = readOnline()
            isStarted = runCatching { connectivityManager.registerDefaultNetworkCallback(callback) }.isSuccess
        }
    }

    @Synchronized
    override fun stop() {
        if (isStarted) {
            isStarted = false
            runCatching { connectivityManager.unregisterNetworkCallback(callback) }
        }
    }

    /** The state right now, for the moments when no callback has come; a refusal of the system counts as offline. */
    @SuppressLint("MissingPermission")
    private fun readOnline(): Boolean = runCatching {
        connectivityManager.getNetworkCapabilities(connectivityManager.activeNetwork)?.hasInternet() == true
    }.getOrDefault(false)

    /** Whether the network really reaches the internet, not only exists. */
    private fun NetworkCapabilities.hasInternet(): Boolean =
        hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}