package org.kimoteru.wallify.core.domain.repository

import kotlinx.coroutines.flow.StateFlow

/** Call [start] while the app is in the foreground and [stop] when it is paused. */
interface ConnectivityRepository {
    /** Kept up to date only between [start] and [stop]. */
    val isOnline: StateFlow<Boolean>

    fun start()

    fun stop()
}