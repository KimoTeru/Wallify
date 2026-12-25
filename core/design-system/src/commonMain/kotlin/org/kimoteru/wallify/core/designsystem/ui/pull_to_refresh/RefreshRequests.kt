package org.kimoteru.wallify.core.designsystem.ui.pull_to_refresh

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

/**
 * Requests to refresh the list on screen that do not come from a gesture (the F5 and Cmd/Ctrl+R keys of the desktop
 * window). The window makes them with [rememberRefreshRequests], passes them to `AppTheme` and calls [request]; the
 * lists do not subscribe: `rememberRefreshIndicator` does.
 */
@Stable
class RefreshRequests {

    private val flow = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    internal val requests: Flow<Unit> = flow

    /** Asks the lists on screen to refresh. A request that nobody listens to at the moment is dropped. */
    fun request() {
        flow.tryEmit(Unit)
    }
}

@Composable
fun rememberRefreshRequests(): RefreshRequests = remember { RefreshRequests() }

/** `null` on a platform without refresh keys: the app that has them provides them in `AppTheme`. */
internal val LocalRefreshRequests = staticCompositionLocalOf<RefreshRequests?> { null }