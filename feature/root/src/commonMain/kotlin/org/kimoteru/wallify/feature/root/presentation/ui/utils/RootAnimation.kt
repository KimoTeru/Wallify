package org.kimoteru.wallify.feature.root.presentation.ui.utils

import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.IntSize
import com.arkivanov.decompose.Child.Created
import com.arkivanov.decompose.FaultyDecomposeApi
import com.arkivanov.decompose.extensions.compose.stack.animation.Direction
import com.arkivanov.decompose.extensions.compose.stack.animation.StackAnimation
import com.arkivanov.decompose.extensions.compose.stack.animation.StackAnimator
import com.arkivanov.decompose.extensions.compose.stack.animation.fade
import com.arkivanov.decompose.extensions.compose.stack.animation.isBack
import com.arkivanov.decompose.extensions.compose.stack.animation.stackAnimation
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.presentation.photo.PhotoFlight
import org.kimoteru.wallify.feature.root.presentation.components.RootGraphComponent.Child

/**
 * A photo flies out of its card, every other screen slides in. The splash only fades: the first screen is where it
 * belongs from the start. Turned off, the screens change at once.
 */
// Only this overload tells the selector about the other screen; it is marked for `movableContentOf` inside.
@OptIn(FaultyDecomposeApi::class)
@Composable
internal fun rememberRootAnimation(flight: PhotoFlight): StackAnimation<Any, Child> {
    val appMotion = AppTheme.motion
    val appDurationAnim = AppTheme.durationAnim

    val windowInfo = LocalWindowInfo.current

    return remember(flight, appDurationAnim, appMotion, windowInfo) {
        stackAnimation { child, otherChild, direction ->
            val isFlying = isFlying(flight, child, otherChild, direction, windowInfo.containerSize)
            val durationMillis = if (isFlying) appDurationAnim.medium else appDurationAnim.small
            val transitionMillis = if (appMotion.isEnabledTransitions) durationMillis else 0

            rootAnimator(child, otherChild, transitionMillis, flight.takeIf { isFlying })
        }
    }
}

/** Whether this change of screens is a flight of a photo: its card is known and lies in the [window]. */
private fun isFlying(
    flight: PhotoFlight,
    child: Created<Any, Child>,
    otherChild: Created<Any, Child>,
    direction: Direction,
    window: IntSize
): Boolean {
    // The list behind a flying photo moves with it; a screen opened over a photo does not.
    val flyingId = (child.instance as? Child.Photo)?.photoId
        ?: (otherChild.instance as? Child.Photo)?.photoId?.takeIf { direction.isBack }

    return flyingId != null && flight.hasStart(photoId = flyingId, window = window)
}

/** How [child] moves while it changes places with [otherChild]; [flight] is set while a photo flies. */
private fun rootAnimator(
    child: Created<Any, Child>,
    otherChild: Created<Any, Child>,
    transitionMillis: Int,
    flight: PhotoFlight?
): StackAnimator = when {
    child.instance is Child.Splash || otherChild.instance is Child.Splash -> {
        fade(animationSpec = tween(transitionMillis))
    }
    child.instance is Child.Photo -> {
        photoTransition(isFlying = flight != null, durationMillis = transitionMillis)
    }
    else -> screenTransition(durationMillis = transitionMillis, flight = flight)
}