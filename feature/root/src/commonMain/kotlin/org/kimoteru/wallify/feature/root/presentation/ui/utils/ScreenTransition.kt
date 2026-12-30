package org.kimoteru.wallify.feature.root.presentation.ui.utils

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.arkivanov.decompose.extensions.compose.stack.animation.StackAnimator
import com.arkivanov.decompose.extensions.compose.stack.animation.stackAnimator
import org.kimoteru.wallify.core.presentation.photo.PhotoFlight
import org.kimoteru.wallify.core.presentation.photo.growListAroundCard

/** Share of the width a screen moves by: a hint of the direction, not a slide over the whole window. */
private const val FRONT_SHIFT = 0.12f

/** Share of the width the screen behind moves by: less than the one in front, so it seems farther. */
private const val BACK_SHIFT = 0.04f

/**
 * Only the layers change on a frame. One animator serves the plain transition and the list a photo flies out of:
 * another one would build the list anew.
 */
internal fun screenTransition(durationMillis: Int, flight: PhotoFlight?): StackAnimator = stackAnimator(
    animationSpec = tween(
        durationMillis = durationMillis,
        easing = if (flight == null) FastOutSlowInEasing else FlightEasing
    )
) { factor, _, content ->
    val progress = rememberUpdatedState(-factor)
    val listModifier = remember(flight) { flight?.let { Modifier.growListAroundCard(it, progress) } }

    content(listModifier ?: Modifier.screenShift(factor))
}

/** [factor] 1…0 is the screen in front, 0…-1 the one behind it. */
internal fun Modifier.screenShift(factor: Float): Modifier = graphicsLayer {
    translationX = size.width * factor * if (factor > 0f) FRONT_SHIFT else BACK_SHIFT
    alpha = 1f - factor.coerceAtLeast(0f)
}