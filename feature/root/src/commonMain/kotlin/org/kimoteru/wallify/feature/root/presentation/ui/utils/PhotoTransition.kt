package org.kimoteru.wallify.feature.root.presentation.ui.utils

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import com.arkivanov.decompose.extensions.compose.stack.animation.StackAnimator
import com.arkivanov.decompose.extensions.compose.stack.animation.stackAnimator
import org.kimoteru.wallify.core.designsystem.ui.blur.LocalScreenCover
import org.kimoteru.wallify.core.presentation.photo.LocalPhotoFlightProgress

/** Leaves at once and lands softly: the emphasized easing of Material. */
internal val FlightEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/** From this share of the flight on the screen of the photo closes the list: before it the list is seen to part. */
private const val COVER_START = 0.55f

/**
 * Transition of the screen of a photo. When [isFlying], its photo flies from the pressed card and back to it, solid all
 * the way, and the screen appears around it; otherwise the screen comes like any other. One animator does both, so the
 * open screen is not built anew when the window is resized and the way back is no longer a flight.
 */
internal fun photoTransition(isFlying: Boolean, durationMillis: Int): StackAnimator = stackAnimator(
    animationSpec = tween(
        durationMillis = durationMillis,
        easing = if (isFlying) FlightEasing else FastOutSlowInEasing
    )
) { factor, _, content ->
    val progress = rememberUpdatedState(1f - factor)
    val cover = remember { derivedStateOf { ((progress.value - COVER_START) / (1f - COVER_START)).coerceIn(0f, 1f) } }
    // Behind another screen the photo moves aside like the rest.
    val isInFlight = isFlying && factor >= 0f

    CompositionLocalProvider(
        LocalPhotoFlightProgress provides progress.takeIf { isInFlight },
        LocalScreenCover provides cover.takeIf { isInFlight }
    ) {
        content(if (isInFlight) Modifier else Modifier.screenShift(factor))
    }
}