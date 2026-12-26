package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource

private const val SCROLL_THRESHOLD = 4f

/**
 * Reports when the floating navigation should hide (the content scrolls down) or come back (the first scroll up).
 * The navigation host keeps [isVisible] in its state and puts the connection on the container of its screens: the
 * scroll of any list inside reaches it through nested scroll, so the screens know nothing about the navigation.
 * [onVisibilityChange] is called once for a change, not on every frame of the scroll. Whoever has changed [isVisible],
 * the way counts anew after that.
 */
@Composable
fun rememberHideOnScrollConnection(
    isVisible: Boolean,
    onVisibilityChange: (Boolean) -> Unit
): NestedScrollConnection {
    val currentOnVisibilityChange by rememberUpdatedState(onVisibilityChange)

    return remember(isVisible) {
        object : NestedScrollConnection {
            /** The way in one direction: a slow finger passes less than the threshold on every frame. */
            private var passed = 0f
            private var isReported = false

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (passed * available.y < 0f) passed = 0f
                passed += available.y

                val target = when {
                    passed < -SCROLL_THRESHOLD -> false
                    passed > SCROLL_THRESHOLD -> true
                    else -> isVisible
                }
                if (target != isVisible && !isReported) {
                    isReported = true
                    currentOnVisibilityChange(target)
                }
                return Offset.Zero
            }
        }
    }
}