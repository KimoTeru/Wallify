package org.kimoteru.wallify.core.presentation.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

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

@Composable
fun ReportContentShown(isShown: Boolean = true) {
    val content = LocalContentShown.current

    LaunchedEffect(content, isShown) {
        if (isShown) content?.report()
    }

    ReportToSystem(isShown)
}

@Composable
internal expect fun ReportToSystem(isShown: Boolean)