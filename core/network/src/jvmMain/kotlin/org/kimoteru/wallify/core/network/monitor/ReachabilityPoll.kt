package org.kimoteru.wallify.core.network.monitor

import java.net.InetSocketAddress
import java.net.Socket
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private val CheckInterval = 5.seconds
private const val CONNECT_TIMEOUT_MILLIS = 3_000

/** Asks [probe] again and again while it is started. Until the first answer the backend is taken for reachable. */
internal class ReachabilityPoll(
    private val scope: CoroutineScope,
    private val probe: () -> Boolean
) {
    val isReachable: StateFlow<Boolean>
        field = MutableStateFlow(true)

    private var job: Job? = null

    @Synchronized
    fun start() {
        if (job?.isActive == true) return

        job = scope.launch {
            while (isActive) {
                val answer = probe()
                // The connect cannot be interrupted: a check that outlived stop() must not overwrite a newer one.
                if (isActive) isReachable.value = answer
                delay(CheckInterval)
            }
        }
    }

    @Synchronized
    fun stop() {
        job?.cancel()
        job = null
    }
}

internal fun isReachable(address: InetSocketAddress): Boolean = runCatching {
    Socket().use { socket -> socket.connect(address, CONNECT_TIMEOUT_MILLIS) }
}.isSuccess