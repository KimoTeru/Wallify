package org.kimoteru.wallify.core.presentation.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.first

/**
 * The longest a splash waits for the content. A failed request ends the wait by itself; this is for one that hangs, so
 * the user is not locked out of the app.
 */
const val CONTENT_WAIT_MILLIS = 10_000L

@Stable
class ContentShown {

    var isShown by mutableStateOf(false)
        private set

    fun report() {
        isShown = true
    }
}

/** `null` where nobody waits (a preview, a test of a screen). */
val LocalContentShown = staticCompositionLocalOf<ContentShown?> { null }

/** [isShown] reads states and is asked again when they change. */
@Composable
fun ReportContentShown(isShown: () -> Boolean) {
    val content = LocalContentShown.current
    val currentIsShown by rememberUpdatedState(isShown)

    LaunchedEffect(content) {
        if (content != null) {
            snapshotFlow { currentIsShown() }.first { it }
            content.report()
        }
    }

    ReportToSystem(isShown)
}

@Composable
internal expect fun ReportToSystem(isShown: () -> Boolean)