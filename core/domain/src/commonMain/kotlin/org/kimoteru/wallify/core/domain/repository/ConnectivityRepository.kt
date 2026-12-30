package org.kimoteru.wallify.core.domain.repository

import kotlinx.coroutines.flow.StateFlow

/** Internet availability. Call [start] while the app is in the foreground and [stop] when it is paused. */
interface ConnectivityRepository {
    /** Whether the internet is reachable; kept up to date between [start] and [stop]. */
    val isOnline: StateFlow<Boolean>

    /** Begins to follow the connection. */
    fun start()

    /** Ends the following, so nothing is spent in the background. */
    fun stop()
}