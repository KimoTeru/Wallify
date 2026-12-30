package org.kimoteru.wallify.core.designsystem.ui.zoom

import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassIconButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLevel
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_zoom_in
import org.kimoteru.wallify.core.resources.generated.resources.common_zoom_out
import org.kimoteru.wallify.core.resources.generated.resources.settings_percent

/** How many times a press of a button changes the scale. */
private const val BUTTON_STEP = 1.5f

/** Turns the scale into the percents the middle button shows. */
private const val PERCENTS = 100

/** Smaller, the scale (a press returns the image to its own size) and larger, for a mouse and a keyboard. */
@Composable
fun ZoomControls(
    modifier: Modifier = Modifier,
    state: ZoomState
) {
    val appPadding = AppTheme.padding

    val steps = rememberZoomSteps(state)

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(appPadding.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlassIconButton(
            icon = AppIcons.Minimize,
            contentDescription = stringResource(Res.string.common_zoom_out),
            level = GlassLevel.Floating,
            onClick = steps::zoomOut
        )

        GlassButton(
            text = stringResource(Res.string.settings_percent, (state.scale * PERCENTS).roundToInt()),
            level = GlassLevel.Floating,
            onClick = steps::reset
        )

        GlassIconButton(
            icon = AppIcons.Add,
            contentDescription = stringResource(Res.string.common_zoom_in),
            level = GlassLevel.Floating,
            onClick = steps::zoomIn
        )
    }
}

/** The steps of [state] for the buttons and the keys. */
@Stable
class ZoomSteps internal constructor(
    private val state: ZoomState,
    private val scope: CoroutineScope,
    private val durationMillis: Int
) {
    /** One step larger, up to the limit. */
    fun zoomIn() = scaleTo((state.scale * BUTTON_STEP).coerceAtMost(ZoomState.MAX_SCALE))

    /** One step smaller, down to the limit. */
    fun zoomOut() = scaleTo((state.scale / BUTTON_STEP).coerceAtLeast(state.minScale))

    /** Back to the size the image has by itself. */
    fun reset() = scaleTo(1f)

    /** Goes smoothly to the [target] scale. */
    private fun scaleTo(target: Float) {
        scope.launch { state.animateScaleTo(target = target, animationSpec = tween(durationMillis)) }
    }
}

/** The steps of [state] that live as long as it is shown. */
@Composable
fun rememberZoomSteps(state: ZoomState): ZoomSteps {
    val appDurationAnim = AppTheme.durationAnim

    val scope = rememberCoroutineScope()

    return remember(state, scope, appDurationAnim) {
        ZoomSteps(state = state, scope = scope, durationMillis = appDurationAnim.smallExtra)
    }
}