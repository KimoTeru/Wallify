package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity

/**
 * A top bar that goes away while the user goes down the list and comes back with the first move up, wherever the list
 * is. A lazy list knows how far it has gone only while its first item is on screen, and a low header leaves before the
 * bar does, so further on the drags are added up here.
 */
@Stable
internal class BarScroll(
    private val settleMillis: Int,
    initialPassed: Float = 0f,
    initialHidden: Float = 0f,
    initialHeight: Float = 0f
) : NestedScrollConnection {

    var scrolledPx: () -> Int = { 0 }

    /**
     * Of the bar. It is measured before the list, so it is known before the first drag. A state, and kept with the
     * rest: the glass of a tab opened again is asked for before the bar is measured, and nothing would tell it later.
     */
    var height by mutableFloatStateOf(initialHeight)

    private var passed by mutableFloatStateOf(initialPassed)
    private var hidden by mutableFloatStateOf(initialHidden)

    /** Changes with every move: a finger takes the bar away from its own way to the end. */
    private var turn = 0

    /** How much of the bar has left the screen. The top of the list is reached without a drag too. */
    val hiddenPx: Float
        get() = if (scrolledPx() == 0) 0f else hidden

    /** How far the list has gone under the bar; zero while no part of the bar is seen. */
    val coveredPx: Float
        get() = when {
            scrolledPx() == 0 || hidden >= height -> 0f
            passed == 0f -> scrolledPx().toFloat()
            else -> passed - hidden
        }

    /** The list may have been moved without a drag, so every drag starts from where it is now. */
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (scrolledPx() == 0) {
            passed = 0f
            hidden = 0f
        } else if (passed == 0f) {
            passed = scrolledPx().toFloat()
        }

        return Offset.Zero
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (consumed.y == 0f) return Offset.Zero

        turn++
        val known = scrolledPx()
        passed = if (known == Int.MAX_VALUE) (passed - consumed.y).coerceAtLeast(0f) else known.toFloat()
        hidden = (hidden - consumed.y).coerceIn(0f, minOf(height, passed))

        return Offset.Zero
    }

    /** A bar let go halfway goes to its nearer end. At the start of the page it stays with the list. */
    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        if (hidden > 0f && hidden < height && passed >= height) moveTo(if (hidden < height / 2) 0f else height)

        return Velocity.Zero
    }

    private suspend fun moveTo(target: Float) {
        val ownTurn = ++turn
        animate(initialValue = hidden, targetValue = target, animationSpec = tween(settleMillis)) { value, _ ->
            if (turn == ownTurn) hidden = value
        }
    }

    companion object {
        fun saver(settleMillis: Int): Saver<BarScroll, Any> = listSaver(
            save = { listOf(it.passed, it.hidden, it.height) },
            restore = { (passed, hidden, height) -> BarScroll(settleMillis, passed, hidden, height) }
        )
    }
}