package org.kimoteru.wallify.feature.splash.presentation.ui.utils

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import org.kimoteru.wallify.core.designsystem.theme.AppTheme

/**
 * The written splash that fades out once [isContentShown] or after [waitMillis], and then calls [onGone] for the
 * caller to remove it.
 */
@Composable
internal fun FadingSplash(
    modifier: Modifier = Modifier,
    isContentShown: Boolean,
    waitMillis: Long,
    onGone: () -> Unit
) {
    val appDurationAnim = AppTheme.durationAnim

    val currentIsShown by rememberUpdatedState(isContentShown)
    val currentOnGone by rememberUpdatedState(onGone)
    val alpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        withTimeoutOrNull(waitMillis) { snapshotFlow { currentIsShown }.first { it } }
        alpha.animateTo(0f, tween(appDurationAnim.small))
        currentOnGone()
    }

    SplashPicture(
        modifier = modifier.graphicsLayer { this.alpha = alpha.value },
        progress = { 1f }
    )
}