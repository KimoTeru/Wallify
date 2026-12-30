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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.unit.Dp
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.blur.LocalBlurKey
import org.kimoteru.wallify.core.designsystem.ui.blur.LocalHazeState
import org.kimoteru.wallify.core.designsystem.ui.blur.blurSource
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIf
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIfNotNull
import org.kimoteru.wallify.core.designsystem.ui.window.LocalWindowCaption

/**
 * The top bar of a scrolling screen. A bar of glass controls (the search, the back button) is pinned and floats over
 * the content without a background of its own ([isBarPinned]). A bar with a title goes away while the user goes down
 * the list and comes back with the first move up ([BarScroll]); over the photos it lies on glass, or the title could
 * not be read, and at the top of the list it has none. A screen only fills [bar] and passes how far its list has
 * scrolled as a lambda (`{ gridState.scrolledPx() }`), which is read only while drawing. [content] is the blur source
 * of the screen (`blurSource`): the screen marks nothing itself.
 *
 * [bar] brings its own top margin (status bar included, see [rememberScreenPadding]). [content] gets the height the
 * list keeps free above its first item as `topPadding`, the gap under the bar included. The dock gets smaller with
 * the scroll by itself (its host listens to the nested scroll of the screens). [action] is the main action of the list
 * ([GlassActionButton]): it floats at the lower corner over the dock, and the list ends above it
 * ([ScreenPadding.bottomUnderAction]).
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
    action: @Composable () -> Unit = {},
    content: @Composable (topPadding: Dp) -> Unit
) {
    val appDurationAnim = AppTheme.durationAnim

    val currentScrolledPx by rememberUpdatedState(scrolledPx)
    val settleMillis = appDurationAnim.smallExtra
    val barScroll = rememberSaveable(saver = BarScroll.saver(settleMillis)) { BarScroll(settleMillis) }
    barScroll.scrolledPx = { currentScrolledPx() }
    val blurKey = remember { Any() }

    CompositionLocalProvider(LocalBlurKey provides blurKey) {
        FloatingBarLayout(
            modifier = modifier,
            barScroll = barScroll,
            isBarPinned = isBarPinned,
            bar = bar,
            action = action,
            content = content
        )
    }
}

/** Lays out the bar, the content under it and the action, the bar measured first. */
@Composable
private fun FloatingBarLayout(
    modifier: Modifier = Modifier,
    barScroll: BarScroll,
    isBarPinned: Boolean,
    bar: @Composable () -> Unit,
    action: @Composable () -> Unit,
    content: @Composable (topPadding: Dp) -> Unit
) {
    val appPadding = AppTheme.padding
    val barGap = appPadding.small

    val screenPadding = rememberScreenPadding()

    SubcomposeLayout(modifier = modifier.fillMaxSize()) { constraints ->
        val looseConstraints = constraints.copy(minWidth = 0, minHeight = 0)

        val barPlaceables = subcompose(FloatingBarSlot.Bar) {
            BarStrip(barScroll = barScroll, isBarPinned = isBarPinned, barGap = barGap, bar = bar)
        }.map { measurable -> measurable.measure(looseConstraints) }

        val barHeight = barPlaceables.maxOfOrNull { placeable -> placeable.height } ?: 0
        barScroll.height = barHeight.toFloat()

        // The content is what the bar, the dock and the sheets blur; the bar is its sibling, not its child.
        val contentPlaceables = subcompose(FloatingBarSlot.Content) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(barScroll)
                    .blurSource()
            ) {
                // Nothing in a source can sample it: glass in the content is a tone unless it has its own backdrop.
                CompositionLocalProvider(LocalHazeState provides null) {
                    content(barHeight.toDp())
                }
            }
        }.map { measurable -> measurable.measure(constraints) }

        val actionPlaceables = subcompose(FloatingBarSlot.Action) {
            Box(modifier = Modifier.padding(end = screenPadding.end, bottom = screenPadding.bottom)) { action() }
        }.map { measurable -> measurable.measure(looseConstraints) }

        layout(constraints.maxWidth, constraints.maxHeight) {
            contentPlaceables.forEach { placeable -> placeable.place(0, 0) }
            barPlaceables.forEach { placeable -> placeable.place((constraints.maxWidth - placeable.width) / 2, 0) }
            actionPlaceables.forEach { placeable ->
                placeable.placeRelative(
                    x = constraints.maxWidth - placeable.width,
                    y = constraints.maxHeight - placeable.height
                )
            }
        }
    }
}

/** The [bar] on its glass, and over it the strip that moves the window of a desktop. */
@Composable
private fun BarStrip(
    barScroll: BarScroll,
    isBarPinned: Boolean,
    barGap: Dp,
    bar: @Composable () -> Unit
) {
    val caption = LocalWindowCaption.current

    // A bar narrower than the strip stays in the middle of the screen.
    Box(contentAlignment = Alignment.TopCenter) {
        // The strip stays when the bar leaves, and only it takes the mouse: photos beside the bar can be pressed.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(caption.height)
                .applyIfNotNull { caption.dragModifier }
        )

        ScrollGlassBar(
            modifier = Modifier.applyIf(!isBarPinned) {
                fillMaxWidth().graphicsLayer { translationY = -barScroll.hiddenPx }
            },
            scrolledPx = { if (isBarPinned) 0 else barScroll.coveredPx.toInt() }
        ) {
            Box(modifier = Modifier.padding(bottom = barGap)) { bar() }
        }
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

/** The parts of the screen that are composed one after another in the layout. */
private enum class FloatingBarSlot {
    Bar,
    Content,
    Action
}