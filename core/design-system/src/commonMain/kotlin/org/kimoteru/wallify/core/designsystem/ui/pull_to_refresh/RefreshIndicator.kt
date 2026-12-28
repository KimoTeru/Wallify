package org.kimoteru.wallify.core.designsystem.ui.pull_to_refresh

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.haptic.Haptic
import org.kimoteru.wallify.core.designsystem.ui.haptic.LocalHaptics
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIf
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_refreshing

private const val REFRESH_INDICATOR_KEY = "refresh_indicator"
private const val FALLBACK_IDLE_MILLIS = 200
private const val REFRESH_START_WAIT_MILLIS = 1_000L

/** Turn of the shutter over a pull to the threshold: two of its blades. */
private const val PULL_ROTATION = SHUTTER_SYMMETRY_DEGREES * 2

/** The shutter "clicks" to this size at the point where letting go asks for a refresh. */
private const val ARMED_SCALE = 1.2f

/**
 * The shutter of a lens at the top of a list that shows a refresh: an item of the grid whose height grows with the
 * pull, stays while the list refreshes (whoever started it: the user or the age of the list) and shrinks to nothing
 * when it is done. Made by [rememberRefreshIndicator], drawn by `PhotoGridLayout`.
 */
@Stable
class RefreshIndicator internal constructor(
    internal val modifier: Modifier,
    /** How much of its area the indicator takes: 0…1, and a little more while the list is pulled past the threshold. */
    internal val fraction: State<Float>,
    /** The list is pulled far enough: letting go now asks for a refresh. */
    internal val isArmed: State<Boolean>,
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
    val appSize = AppTheme.size

    val scope = rememberCoroutineScope()
    val thresholdPx = with(LocalDensity.current) { appSize.refreshIndicator.threshold.toPx() }
    val idleMillis = appDuration.smallExtra.takeIf { it > 0 } ?: FALLBACK_IDLE_MILLIS
    val refreshing = rememberUpdatedState(isRefreshing)
    val currentOnRefresh = rememberUpdatedState(onRefresh)
    val refreshRequests = LocalRefreshRequests.current

    val pullFraction = remember { mutableFloatStateOf(0f) }
    val refreshProgress = animateFloatAsState(
        targetValue = if (isRefreshing) 1f else 0f,
        animationSpec = tween(durationMillis = appDuration.small),
        label = "refreshIndicatorProgress"
    )
    val fraction = remember { derivedStateOf { max(pullFraction.floatValue, refreshProgress.value) } }
    val isArmed = remember { derivedStateOf { pullFraction.floatValue >= 1f } }

    val connection = remember(thresholdPx, idleMillis, appDuration.small) {
        val mark = TimeSource.Monotonic.markNow()

        PullConnection(
            tracker = PullTracker(
                thresholdPx = thresholdPx,
                releasesOnIdle = isPullReleasedOnIdle,
                idleMillis = idleMillis.toLong()
            ),
            scope = scope,
            pullFraction = pullFraction,
            settleMillis = appDuration.small,
            isRefreshing = { refreshing.value },
            onRefresh = { currentOnRefresh.value() },
            nowMs = { mark.elapsedNow().inWholeMilliseconds }
        )
    }

    val haptics = LocalHaptics.current

    LaunchedEffect(haptics, isArmed) {
        snapshotFlow { isArmed.value }.collect { isPulledEnough -> if (isPulledEnough) haptics.play(Haptic.Threshold) }
    }

    LaunchedEffect(refreshRequests) {
        refreshRequests?.requests?.collect {
            if (!refreshing.value) currentOnRefresh.value()
        }
    }

    return RefreshIndicator(
        modifier = Modifier.nestedScroll(connection),
        fraction = fraction,
        isArmed = isArmed,
        isRefreshing = refreshing
    )
}

/**
 * Feeds [tracker] with the scroll the list does not take: pulls on a downward one at the top edge, retracts on an
 * upward one while pulled, and lets go at a fling (a touch) or after the idle time (a wheel, a trackpad).
 */
private class PullConnection(
    private val tracker: PullTracker,
    private val scope: CoroutineScope,
    private val pullFraction: MutableFloatState,
    private val settleMillis: Int,
    private val isRefreshing: () -> Boolean,
    private val onRefresh: () -> Unit,
    private val nowMs: () -> Long
) : NestedScrollConnection {

    private var settleJob: Job? = null
    private var idleJob: Job? = null

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || available.y >= 0f || tracker.distance <= 0f) return Offset.Zero

        settleJob?.cancel()
        val taken = tracker.retract(delta = available.y, nowMs = nowMs())
        pullFraction.floatValue = tracker.fraction
        scheduleIdleRelease()

        return Offset(0f, taken)
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || available.y <= 0f || isRefreshing()) return Offset.Zero

        settleJob?.cancel()
        val taken = tracker.pull(delta = available.y, nowMs = nowMs())
        pullFraction.floatValue = tracker.fraction
        scheduleIdleRelease()

        return Offset(0f, taken)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (tracker.distance <= 0f) return Velocity.Zero

        release()

        return Velocity(0f, available.y)
    }

    private fun scheduleIdleRelease() {
        idleJob?.cancel()

        if (!tracker.releasesOnIdle) return

        idleJob = scope.launch {
            delay(tracker.idleMillis)
            if (tracker.isIdle(nowMs())) release()
        }
    }

    private fun release() {
        idleJob?.cancel()

        if (settleJob?.isActive == true || tracker.distance <= 0f) return

        val isTriggered = tracker.release()

        if (isTriggered) onRefresh()

        settleJob = scope.launch {
            if (isTriggered) {
                // Held in place until the list reports the refresh, otherwise the shutter would dip and come back.
                settle(target = min(tracker.fraction, 1f))
                withTimeoutOrNull(REFRESH_START_WAIT_MILLIS) { snapshotFlow { isRefreshing() }.first { it } }
            }

            settle(target = 0f)
        }
    }

    private suspend fun settle(target: Float) {
        animate(
            initialValue = tracker.fraction,
            targetValue = target,
            animationSpec = tween(durationMillis = settleMillis)
        ) { value, _ ->
            tracker.settle(value)
            pullFraction.floatValue = value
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
    val appDuration = AppTheme.durationAnim
    val appSize = AppTheme.size

    val description = stringResource(Res.string.common_refreshing)

    // A running transition redraws every frame, so it exists only while something loads.
    val loop = if (isRunning && appDuration.small > 0) rememberShutterLoop(appDuration.largeExtra) else null
    val scale = animateFloatAsState(
        targetValue = if (isArmed) ARMED_SCALE else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "shutterClick"
    )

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
        Shutter(
            modifier = Modifier.graphicsLayer {
                val shown = fraction().coerceIn(0f, 1f)
                alpha = shown
                scaleX = scale.value * shown
                scaleY = scale.value * shown
            },
            openness = { loop?.let { breath(it.value) } ?: fraction() },
            rotationDegrees = { loop?.let { it.value * SHUTTER_SYMMETRY_DEGREES * 2 } ?: (fraction() * PULL_ROTATION) }
        )
    }
}

/** Open at both ends of the loop, where the pull has left the blades, and almost closed in the middle. */
private fun breath(progress: Float): Float = (0.55f + 0.45f * cos(2 * PI * progress)).toFloat()

@Composable
private fun rememberShutterLoop(durationMillis: Int): State<Float> =
    rememberInfiniteTransition(label = "shutterLoop").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shutterLoopProgress"
    )