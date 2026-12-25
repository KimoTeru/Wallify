package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.unit.Dp
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.blur.LocalHazeState
import org.kimoteru.wallify.core.designsystem.ui.blur.blurSource
import org.kimoteru.wallify.core.designsystem.ui.window.LocalWindowCaption

/**
 * The top bar of a scrolling screen. It has no background of its own: a stripe or a gradient across the window would
 * lie over the photos. A bar of glass controls (the search, the back button) is pinned and floats over the content
 * ([isBarPinned]). A bar with a title is the start of the page: it scrolls away with the list and comes back at its
 * top. A screen only fills [bar] and passes how far its list has scrolled as a lambda (`{ gridState.scrolledPx() }`),
 * which is read only while drawing. [content] is the blur source of the screen (`blurSource`): the screen marks
 * nothing itself.
 *
 * [bar] brings its own top margin (status bar included, see [rememberScreenPadding]). [content] gets the height the
 * list keeps free above its first item as `topPadding`, the gap under the bar included. The dock gets smaller with
 * the scroll by itself (its host listens to the nested scroll of the screens).
 *
 * The bar is measured before the content is composed, in the same frame (the way `Scaffold` does it), so the list
 * gets its real top padding on the very first frame. With the height kept in a state from `onSizeChanged` the first
 * frame of every opened tab had no room for the bar, and the list jumped down on the next one.
 */
@Composable
fun FloatingBarScreen(
    modifier: Modifier = Modifier,
    scrolledPx: () -> Int,
    isBarPinned: Boolean,
    bar: @Composable () -> Unit,
    content: @Composable (topPadding: Dp) -> Unit
) {
    val appPadding = AppTheme.padding
    val barGap = appPadding.small

    val currentScrolledPx by rememberUpdatedState(scrolledPx)
    val distance = rememberSaveable(saver = ScrollDistance.Saver) { ScrollDistance() }
    distance.scrolledPx = { currentScrolledPx() }

    SubcomposeLayout(modifier = modifier.fillMaxSize()) { constraints ->
        val looseConstraints = constraints.copy(minWidth = 0, minHeight = 0)

        val barPlaceables = subcompose(FloatingBarSlot.Bar) {
            val caption = LocalWindowCaption.current
            // The strip stays when the bar leaves, and only it takes the mouse: photos beside the bar can be pressed.
            Box(modifier = Modifier.fillMaxWidth().height(caption.height).then(caption.dragModifier))

            Box(
                modifier = Modifier
                    .graphicsLayer { if (!isBarPinned) translationY = -distance.upTo(size.height) }
                    .padding(bottom = barGap)
            ) {
                bar()
            }
        }.map { measurable -> measurable.measure(looseConstraints) }

        val barHeight = barPlaceables.maxOfOrNull { placeable -> placeable.height } ?: 0

        // The content is what the bar, the dock and the sheets blur; the bar is its sibling, not its child.
        val contentPlaceables = subcompose(FloatingBarSlot.Content) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(distance)
                    .blurSource()
            ) {
                // Nothing in a source can sample it: glass in the content is a tone unless it has its own backdrop.
                CompositionLocalProvider(LocalHazeState provides null) {
                    content(barHeight.toDp())
                }
            }
        }.map { measurable -> measurable.measure(constraints) }

        layout(constraints.maxWidth, constraints.maxHeight) {
            contentPlaceables.forEach { placeable -> placeable.place(0, 0) }
            barPlaceables.forEach { placeable -> placeable.place((constraints.maxWidth - placeable.width) / 2, 0) }
        }
    }
}

/**
 * How far the content has gone up since its top. A lazy list knows it only while its first item is on screen, and a
 * low header leaves before the bar does, so the drags are added up here and the list tells only that it is at the top.
 */
@Stable
internal class ScrollDistance(initial: Float = 0f) : NestedScrollConnection {

    var scrolledPx: () -> Int = { 0 }

    private var passed by mutableFloatStateOf(initial)

    /** The distance, no more than [limit]; all of it when the list was opened or moved to its middle without a drag. */
    fun upTo(limit: Float): Float = when {
        scrolledPx() == 0 -> 0f
        passed == 0f -> scrolledPx().toFloat().coerceAtMost(limit)
        else -> passed.coerceAtMost(limit)
    }

    /** The list may have come back to its top without a drag, so every drag that starts there counts from zero. */
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (scrolledPx() == 0) passed = 0f
        return Offset.Zero
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        passed = if (scrolledPx() == 0) 0f else (passed - consumed.y).coerceAtLeast(0f)
        return Offset.Zero
    }

    companion object {
        val Saver: Saver<ScrollDistance, Float> = Saver(save = { it.passed }, restore = { ScrollDistance(it) })
    }
}

/**
 * How far a staggered grid has scrolled. Once the first item has left, the exact distance is gone: the largest number
 * only says that the grid is not at its top. The grid starts with the refresh line (`PhotoGridLayout`), which is
 * zero high while idle and only adds the grid spacing, so the scroll in the first card counts after that spacing.
 */
fun LazyStaggeredGridState.scrolledPx(): Int = when (firstVisibleItemIndex) {
    0 -> firstVisibleItemScrollOffset
    1 -> layoutInfo.mainAxisItemSpacing + firstVisibleItemScrollOffset
    else -> Int.MAX_VALUE
}

/** How far a list has scrolled; like in a grid, only while its first item is on screen. */
fun LazyListState.scrolledPx(): Int = if (firstVisibleItemIndex == 0) firstVisibleItemScrollOffset else Int.MAX_VALUE

private enum class FloatingBarSlot {
    Bar,
    Content
}