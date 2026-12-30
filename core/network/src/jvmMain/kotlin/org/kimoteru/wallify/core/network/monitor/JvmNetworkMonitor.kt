package org.kimoteru.wallify.core.network.monitor

import java.net.InetSocketAddress
import java.net.URI
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.network.config.API_BASE_URL
import org.koin.core.annotation.Singleton

private const val HTTPS_PORT = 443

/**
 * The JVM has no system connectivity callback, and an interface that is up says nothing about the internet (VPN,
 * Docker and VM adapters are always up), so the API host itself is probed. The probe blocks: IO dispatcher.
 */
@Singleton
internal class JvmNetworkMonitor(
    appDispatchers: AppDispatchers
) : NetworkMonitor {
    private val poll = ReachabilityPoll(CoroutineScope(SupervisorJob() + appDispatchers.io)) {
        isReachable(InetSocketAddress(URI(API_BASE_URL).host, HTTPS_PORT))
    }

    override val isOnline: StateFlow<Boolean> = poll.isReachable

    override fun start() = poll.start()

    override fun stop() = poll.stop()
}