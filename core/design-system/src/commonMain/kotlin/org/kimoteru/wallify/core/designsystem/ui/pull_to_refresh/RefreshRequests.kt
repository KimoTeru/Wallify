package org.kimoteru.wallify.core.designsystem.ui.pull_to_refresh

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

/** Longer than the wait before a held key repeats itself. */
private val KEY_PAUSE = 1.seconds

/**
 * Requests to refresh the list on screen that do not come from a gesture (the F5 and Cmd/Ctrl+R keys of the desktop
 * window). The window makes them with [rememberRefreshRequests], passes them to `AppTheme` and calls [request]; the
 * lists do not subscribe: `rememberRefreshIndicator` does.
 *
 * A held key asks again and again, and the backend answers only so many requests an hour: until the key has been quiet
 * for [KEY_PAUSE], only its first request counts.
 */
@Stable
class RefreshRequests internal constructor(private val timeSource: TimeSource) {

    /** When a refresh was last asked for, to tell a held key. */
    private var lastAsked: TimeMark? = null

    /** Carries the requests to the lists on screen. */
    private val flow = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    /** What the lists listen to. */
    internal val requests: Flow<Unit> = flow

    /** Asks the lists on screen to refresh. A request that nobody listens to at the moment is dropped. */
    fun request() {
        val hasListeners = flow.subscriptionCount.value > 0

        if (hasListeners) {
            val isHeld = lastAsked?.let { mark -> mark.elapsedNow() < KEY_PAUSE } == true
            lastAsked = timeSource.markNow()

            if (!isHeld) flow.tryEmit(Unit)
        }
    }
}

/** The requests of one window. */
@Composable
fun rememberRefreshRequests(): RefreshRequests = remember { RefreshRequests(TimeSource.Monotonic) }

/** `null` on a platform without refresh keys: the app that has them provides them in `AppTheme`. */
internal val LocalRefreshRequests = staticCompositionLocalOf<RefreshRequests?> { null }