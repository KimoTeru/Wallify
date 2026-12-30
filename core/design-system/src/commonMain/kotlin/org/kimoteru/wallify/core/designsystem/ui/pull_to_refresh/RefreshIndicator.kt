package org.kimoteru.wallify.core.designsystem.ui.pull_to_refresh

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.time.TimeSource
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.haptic.Haptic
import org.kimoteru.wallify.core.designsystem.ui.haptic.LocalHaptics
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIf
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_refreshing

/** Key and content type of the indicator item of a grid. */
private const val REFRESH_INDICATOR_KEY = "refresh_indicator"

/** The pause that ends a pull when the animations are off and give no duration to take. */
private const val FALLBACK_IDLE_MILLIS = 200

/**
 * The shutter of a lens at the top of a list that shows a refresh: an item of the grid whose height grows with the
 * pull, stays while the list refreshes (whoever started it: the user or the age of the list) and shrinks to nothing
 * when it is done. Made by [rememberRefreshIndicator], drawn by `PhotoGridLayout`.
 */
@Stable
class RefreshIndicator internal constructor(
    /** Takes the pull from the scroll of the list. */
    internal val modifier: Modifier,
    /** How much of its area the indicator takes: 0…1, and a little more while the list is pulled past the threshold. */
    internal val fraction: State<Float>,
    /** The list is pulled far enough: letting go now asks for a refresh. */
    internal val isArmed: State<Boolean>,
    /** Whether the list is refreshing now. */
    internal val isRefreshing: State<Boolean>
)

/**
 * Pull to refresh as an item of a list. A downward scroll the list cannot take at its top edge pulls the indicator
 * ([PullTracker]); letting go past the threshold asks for a refresh, a shorter pull collapses back. A touch gesture
 * lets go at its fling; a desktop wheel or trackpad has no such end, so the pull is let go when no scroll arrives for
 * a moment ([isPullReleasedOnIdle]). [isRefreshing] is the state of the list, so a refresh by age of the list shows
 * the same indicator. The keys of the desktop window come through [LocalRefreshRequests].
 */
@Composable
fun rememberRefreshIndicator(
    isRefreshing: Boolean,
    onRefresh: () -> Unit
): RefreshIndicator {
    val appDuration = AppTheme.durationAnim

    val refreshing = rememberUpdatedState(isRefreshing)
    val currentOnRefresh = rememberUpdatedState(onRefresh)
    val pullFraction = remember { mutableFloatStateOf(0f) }
    val refreshProgress = animateFloatAsState(
        targetValue = if (isRefreshing) 1f else 0f,
        animationSpec = tween(durationMillis = appDuration.small),
        label = "refreshIndicatorProgress"
    )
    val fraction = remember { derivedStateOf { max(pullFraction.floatValue, refreshProgress.value) } }
    val isArmed = remember { derivedStateOf { pullFraction.floatValue >= 1f } }
    val source = remember { PullSource(pullFraction, refreshing, currentOnRefresh) }
    val connection = rememberPullConnection(source)

    val indicator = RefreshIndicator(
        modifier = Modifier.nestedScroll(connection),
        fraction = fraction,
        isArmed = isArmed,
        isRefreshing = refreshing
    )

    ArmedHapticEffect(indicator)
    RefreshRequestsEffect(source)

    return indicator
}

/** What the pull writes to and asks, one object for the life of the indicator; its states are read when used. */
@Stable
private class PullSource(
    /** How far the list is pulled, written by the pull. */
    val pullFraction: MutableFloatState,
    /** Whether the list is refreshing now. */
    val isRefreshing: State<Boolean>,
    /** Asks the list for a refresh. */
    val onRefresh: State<() -> Unit>
)

/** The connection that pulls the indicator by the scroll of the list, made anew with the size or the speed. */
@Composable
private fun rememberPullConnection(source: PullSource): PullConnection {
    val appSize = AppTheme.size
    val appDuration = AppTheme.durationAnim

    val scope = rememberCoroutineScope()
    val thresholdPx = with(LocalDensity.current) { appSize.refreshIndicator.threshold.toPx() }
    val idleMillis = appDuration.smallExtra.takeIf { it > 0 } ?: FALLBACK_IDLE_MILLIS

    return remember(thresholdPx, idleMillis, appDuration.small) {
        val mark = TimeSource.Monotonic.markNow()

        PullConnection(
            tracker = PullTracker(
                thresholdPx = thresholdPx,
                isReleasedOnIdle = isPullReleasedOnIdle,
                idleMillis = idleMillis.toLong()
            ),
            scope = scope,
            pullFraction = source.pullFraction,
            settleMillis = appDuration.small,
            isRefreshing = { source.isRefreshing.value },
            onRefresh = { source.onRefresh.value() },
            nowMillis = { mark.elapsedNow().inWholeMilliseconds }
        )
    }
}

/** Vibrates when the pull crosses the threshold. */
@Composable
private fun ArmedHapticEffect(indicator: RefreshIndicator) {
    val haptics = LocalHaptics.current

    LaunchedEffect(haptics, indicator.isArmed) {
        snapshotFlow { indicator.isArmed.value }.collect { isPulledEnough ->
            if (isPulledEnough) haptics.play(Haptic.Threshold)
        }
    }
}

/** Refreshes the list by the keys of the desktop window, unless it is refreshing already. */
@Composable
private fun RefreshRequestsEffect(source: PullSource) {
    val refreshRequests = LocalRefreshRequests.current

    LaunchedEffect(refreshRequests) {
        refreshRequests?.requests?.collect {
            if (!source.isRefreshing.value) source.onRefresh.value()
        }
    }
}

/**
 * The indicator as the first item of a grid: zero high while idle, so it never has to be inserted above the cards.
 * [topInset] is what lies over the top of the grid (a floating bar over a photo that starts at the edge): the pulled
 * list opens that much more, and the shutter comes out from under it.
 */
internal fun LazyStaggeredGridScope.refreshIndicatorItem(indicator: RefreshIndicator, topInset: Dp) {
    item(
        key = REFRESH_INDICATOR_KEY,
        span = StaggeredGridItemSpan.FullLine,
        contentType = REFRESH_INDICATOR_KEY
    ) {
        val isRefreshing by indicator.isRefreshing
        val isArmed by indicator.isArmed

        ShutterIndicator(
            modifier = Modifier.layout { measurable, constraints ->
                val inset = (topInset.toPx() * indicator.fraction.value).roundToInt()
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height + inset) { placeable.place(x = 0, y = inset) }
            },
            fraction = { indicator.fraction.value },
            isArmed = isArmed,
            isRunning = isRefreshing
        )
    }
}

/**
 * The shutter at the end of a list while its next page loads: the same one as at the top, it opens as it grows and
 * pushes the end of the list up instead of appearing at once.
 */
@Composable
fun AppendIndicator() {
    val appDuration = AppTheme.durationAnim

    val fraction = remember { Animatable(0f) }

    LaunchedEffect(fraction) {
        fraction.animateTo(1f, tween(durationMillis = appDuration.small))
    }

    ShutterIndicator(
        fraction = { fraction.value },
        isArmed = false,
        isRunning = true
    )
}

/**
 * The shutter in an area as high as [fraction] of it. While the list is pulled the blades open and turn after the
 * finger, and "click" once when [isArmed]; while [isRunning] they turn and breathe by themselves.
 */
@Composable
private fun ShutterIndicator(
    modifier: Modifier = Modifier,
    fraction: () -> Float,
    isArmed: Boolean,
    isRunning: Boolean
) {
    val appSize = AppTheme.size
    val appDuration = AppTheme.durationAnim

    val description = stringResource(Res.string.common_refreshing)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds()
            .layout { measurable, constraints ->
                val area = appSize.refreshIndicator.area.roundToPx()
                val height = (area * fraction()).roundToInt()
                val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = area))

                // In the middle of what the pull has opened: the shutter comes from behind the edge.
                layout(placeable.width, height) { placeable.place(0, (height - placeable.height) / 2) }
            }
            .applyIf(isRunning) {
                semantics {
                    contentDescription = description
                    progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
                }
            },
        contentAlignment = Alignment.Center
    ) {
        MovingShutter(
            fraction = fraction,
            isArmed = isArmed,
            isRunning = isRunning && appDuration.small > 0
        )
    }
}