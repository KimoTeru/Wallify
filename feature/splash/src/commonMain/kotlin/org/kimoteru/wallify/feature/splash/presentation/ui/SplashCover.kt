package org.kimoteru.wallify.feature.splash.presentation.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import org.kimoteru.wallify.core.presentation.ui.CONTENT_WAIT_MILLIS
import org.kimoteru.wallify.feature.splash.presentation.ui.utils.FadingSplash

/**
 * The written splash over the first screen. It leaves when the screen has its content ([isContentShown]), or after
 * [waitMillis] if a request hangs.
 */
@Composable
fun SplashCover(
    modifier: Modifier = Modifier,
    isContentShown: Boolean,
    waitMillis: Long = CONTENT_WAIT_MILLIS
) {
    var isGone by rememberSaveable { mutableStateOf(false) }

    if (!isGone) {
        FadingSplash(
            modifier = modifier,
            isContentShown = isContentShown,
            waitMillis = waitMillis,
            onGone = { isGone = true }
        )
    }
}