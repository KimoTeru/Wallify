package org.kimoteru.wallify.core.network.monitor

import java.net.InetSocketAddress
import java.net.URI
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.network.config.API_BASE_URL
import org.koin.core.annotation.Singleton

/** The port the check connects to, the one the API itself is reached on. */
private const val HTTPS_PORT = 443

/**
 * The JVM has no system connectivity callback, and an interface that is up says nothing about the internet (VPN,
 * Docker and VM adapters are always up). So while it is started, the monitor opens a TCP connection to the API host
 * every few seconds ([ReachabilityPoll]): online is the backend the app talks to being reachable. The check blocks, so
 * it runs on the IO dispatcher. The state starts as online and is corrected by the first check.
 */
@Singleton
internal class JvmNetworkMonitor(
    appDispatchers: AppDispatchers
) : NetworkMonitor {
    /** The repeated check of the API host. */
    private val poll = ReachabilityPoll(CoroutineScope(SupervisorJob() + appDispatchers.io)) {
        isReachable(InetSocketAddress(URI(API_BASE_URL).host, HTTPS_PORT))
    }

    override val isOnline: StateFlow<Boolean> = poll.isReachable

    override fun start() = poll.start()

    override fun stop() = poll.stop()
}