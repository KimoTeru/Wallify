package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import org.kimoteru.wallify.core.designsystem.theme.AppTheme

/**
 * The floating dock gets smaller with the finger that scrolls the content down and grows back the same way. Let go
 * halfway, it moves on to the nearer size. It never leaves the screen: the user always sees where they are, and any tab
 * is one press away. The navigation host puts the connection on the container of its screens and gives [squeeze] to
 * [GlassDock]: the scroll of any list inside comes through nested scroll, so the screens know nothing about the
 * navigation. Content that fits its screen scrolls nothing, and the dock stays as it is.
 */
@Stable
class DockScroll internal constructor(
    private val distancePx: Float,
    private val settleMillis: Int
) : NestedScrollConnection {

    /** 0 is the whole dock, 1 is the small one. Read it only while the dock is laid out or drawn. */
    var squeeze by mutableFloatStateOf(0f)
        private set

    /** Changes with every move: a finger that comes back takes the dock away from its own way to the end. */
    private var turn = 0

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        // At the top of a list there is nothing to scroll back, but a pull down still brings the whole dock.
        val moved = consumed.y + available.y.coerceAtLeast(0f)
        if (moved != 0f) {
            turn++
            squeeze = (squeeze - moved / distancePx).coerceIn(0f, 1f)
        }

        return Offset.Zero
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        moveTo(if (squeeze < 0.5f) 0f else 1f)
        return Velocity.Zero
    }

    /** Another tab is opened: its content is at another place, and the dock says where the user is. */
    suspend fun expand() = moveTo(0f)

    /** Takes the dock by itself to the [target] size, unless a finger moves it again. */
    private suspend fun moveTo(target: Float) {
        if (squeeze != target) {
            val ownTurn = ++turn
            animate(initialValue = squeeze, targetValue = target, animationSpec = tween(settleMillis)) { value, _ ->
                if (turn == ownTurn) squeeze = value
            }
        }
    }
}

/** The finger goes the height of the dock while it changes from one size to the other. */
@Composable
fun rememberDockScroll(): DockScroll {
    val appSize = AppTheme.size
    val appDurationAnim = AppTheme.durationAnim

    val distancePx = with(LocalDensity.current) { appSize.navigation.dockHeight.toPx() }

    return remember(appDurationAnim, distancePx) {
        DockScroll(distancePx = distancePx, settleMillis = appDurationAnim.smallExtra)
    }
}