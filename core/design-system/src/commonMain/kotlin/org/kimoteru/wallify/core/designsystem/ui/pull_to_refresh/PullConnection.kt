package org.kimoteru.wallify.core.designsystem.ui.pull_to_refresh

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlin.math.min
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private const val REFRESH_START_WAIT_MILLIS = 1_000L

internal class PullConnection(
    private val tracker: PullTracker,
    private val scope: CoroutineScope,
    private val pullFraction: MutableFloatState,
    private val settleMillis: Int,
    private val isRefreshing: () -> Boolean,
    private val onRefresh: () -> Unit,
    private val nowMillis: () -> Long
) : NestedScrollConnection {

    private var settleJob: Job? = null

    private var idleJob: Job? = null

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        val canRetract = source == NestedScrollSource.UserInput && available.y < 0f && tracker.distance > 0f

        return if (canRetract) move { tracker.retract(delta = available.y, nowMillis = nowMillis()) } else Offset.Zero
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        val canPull = source == NestedScrollSource.UserInput && available.y > 0f && !isRefreshing()

        return if (canPull) move { tracker.pull(delta = available.y, nowMillis = nowMillis()) } else Offset.Zero
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        val isPulled = tracker.distance > 0f

        if (isPulled) release()

        return if (isPulled) Velocity(0f, available.y) else Velocity.Zero
    }

    private fun move(take: () -> Float): Offset {
        settleJob?.cancel()
        val taken = take()
        pullFraction.floatValue = tracker.fraction
        scheduleIdleRelease()

        return Offset(0f, taken)
    }

    private fun scheduleIdleRelease() {
        idleJob?.cancel()

        if (tracker.isReleasedOnIdle) {
            idleJob = scope.launch {
                delay(tracker.idleMillis)
                if (tracker.isIdle(nowMillis())) release()
            }
        }
    }

    private fun release() {
        idleJob?.cancel()

        val isSettling = settleJob?.isActive == true

        if (!isSettling && tracker.distance > 0f) finishPull()
    }

    private fun finishPull() {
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