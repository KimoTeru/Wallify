package org.kimoteru.wallify.feature.photo.presentation.ui.utils

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.presentation.ui.PlatformBackHandler

/** Leaves at once and lands softly: the emphasized easing of Material, the one a photo opens with. */
internal val SetupEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/** The labels come when the screens are almost apart: before it they would lie over them. */
private const val LABEL_START = 0.8f

/**
 * How the setup opens over the photo and leaves: the screens come to the middle from the sides and part again. The
 * setup is gone from the state of the photo only when it has left, so [close] ends with a call.
 */
@Stable
internal class SetupMotion(
    private val scope: CoroutineScope,
    private val openMillis: Int,
    private val closeMillis: Int,
    isOpen: Boolean
) {
    /** The one value the whole movement follows. */
    private val animatable = Animatable(if (isOpen) 1f else 0f)

    /** The way out has started: a second press does not start it again. */
    private var isClosing = false

    /** 0 is the photo under the setup, 1 is the open setup. Read only while drawing. */
    val progress: Float
        get() = animatable.value

    /** The background of the setup comes with it, or the photo under it would go dark at once. */
    val cover: State<Float> = animatable.asState()

    /** Brings the setup in from where it stands. */
    suspend fun open() {
        animatable.animateTo(1f, tween(openMillis, easing = SetupEasing))
    }

    /** Takes the setup away and then calls [onClosed]; does nothing while it is leaving already. */
    fun close(onClosed: () -> Unit) {
        val canClose = !isClosing

        if (canClose) {
            isClosing = true
            scope.launch {
                animatable.animateTo(0f, tween(closeMillis, easing = SetupEasing))
                onClosed()
            }
        }
    }
}

/** [onClosed] is called when the setup has left by the back button. */
@Composable
internal fun rememberSetupMotion(onClosed: () -> Unit): SetupMotion {
    val appMotion = AppTheme.motion
    val appDurationAnim = AppTheme.durationAnim

    var wasOpen by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val motion = remember {
        SetupMotion(
            scope = scope,
            openMillis = if (appMotion.isEnabledTransitions) appDurationAnim.medium else 0,
            closeMillis = if (appMotion.isEnabledTransitions) appDurationAnim.small else 0,
            isOpen = wasOpen
        )
    }

    LaunchedEffect(motion) {
        wasOpen = true
        motion.open()
    }

    PlatformBackHandler(onBack = { motion.close(onClosed) })

    return motion
}

/** How much of the labels is seen at [progress] of a movement. */
internal fun labelAlpha(progress: Float): Float = ((progress - LABEL_START) / (1f - LABEL_START)).coerceIn(0f, 1f)

/** Where one of the screens is drawn, from the middle of the place they have. */
internal data class ScreenPosition(val scale: Float, val shift: Offset)

/** [place] is what the header and the panel leave, [screen] is the real size of the screens; all of it in pixels. */
internal data class ScreensPlace(
    val place: Size,
    val screen: Size,
    val gap: Float,
    val labelHeight: Float
) {
    /** How much a screen shrinks to fit alone. */
    private val aloneScale = scaleFor(count = 1, height = place.height - gap * 2)

    /** How much two screens shrink to fit side by side with their labels. */
    private val pairScale = scaleFor(count = 2, height = place.height - gap * 2 - labelHeight)

    /**
     * [pair] is 0 for one screen and 1 for two, [side] is -1 for the left one of two and 1 for the right one: further
     * from 0 the screen goes out.
     */
    fun at(pair: Float, side: Float): ScreenPosition = ScreenPosition(
        scale = lerp(aloneScale, pairScale, pair),
        shift = Offset(
            x = side * (screen.width * pairScale + gap) / 2,
            y = -pair * labelHeight / 2
        )
    )

    /** The label is under its screen, from the middle of the place too. */
    val labelTop: Float = screen.height * pairScale / 2

    /** How far a screen stands on its side before the setup opens: nothing of it is seen. */
    fun outside(scale: Float): Float = (place.width + screen.width * scale) / 2

    /** The scale at which [count] screens fit in the width of the place and in [height], never over 1. */
    private fun scaleFor(count: Int, height: Float): Float = minOf(
        (place.width - gap * (count + 1)) / (screen.width * count),
        height / screen.height,
        1f
    ).coerceAtLeast(0f)
}