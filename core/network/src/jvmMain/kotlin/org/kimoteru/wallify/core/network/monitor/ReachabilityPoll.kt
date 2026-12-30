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

/** Pause between checks: the return of the network is noticed soon and almost nothing is spent. */
private val CheckInterval = 5.seconds

/** A host that does not answer for this long counts as unreachable. */
private const val CONNECT_TIMEOUT_MILLIS = 3_000

/** Asks [probe] again and again while it is started. Until the first answer the backend is taken for reachable. */
internal class ReachabilityPoll(
    private val scope: CoroutineScope,
    private val probe: () -> Boolean
) {
    /** The answer of the last check, for the message about no network. */
    val isReachable: StateFlow<Boolean>
        field = MutableStateFlow(true)

    /** The running loop of checks, `null` while stopped. */
    private var job: Job? = null

    /** Starts the checks; a second call while they run does nothing. */
    @Synchronized
    fun start() {
        val isPolling = job?.isActive == true
        if (!isPolling) job = scope.launch { poll() }
    }

    /** Ends the checks, the last answer stays. */
    @Synchronized
    fun stop() {
        job?.cancel()
        job = null
    }

    /** The loop of checks, it lives until its coroutine is cancelled. */
    private suspend fun CoroutineScope.poll() {
        while (isActive) {
            val answer = probe()
            // The connect cannot be interrupted: a check that outlived stop() must not overwrite a newer one.
            if (isActive) isReachable.value = answer
            delay(CheckInterval)
        }
    }
}

/** Whether a TCP connection to [address] opens in time. */
internal fun isReachable(address: InetSocketAddress): Boolean = runCatching {
    Socket().use { socket -> socket.connect(address, CONNECT_TIMEOUT_MILLIS) }
}.isSuccess