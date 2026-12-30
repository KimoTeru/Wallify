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

/** How long the indicator waits for the list to report the refresh it has asked for. */
private const val REFRESH_START_WAIT_MILLIS = 1_000L

/**
 * Feeds [tracker] with the scroll the list does not take: pulls on a downward one at the top edge, retracts on an
 * upward one while pulled, and lets go at a fling (a touch) or after the idle time (a wheel, a trackpad).
 */
internal class PullConnection(
    /** How far the list is pulled. */
    private val tracker: PullTracker,
    /** Runs the release and the way back. */
    private val scope: CoroutineScope,
    /** What the indicator draws by: the share of the threshold. */
    private val pullFraction: MutableFloatState,
    /** How long the way back takes. */
    private val settleMillis: Int,
    /** Whether the list is refreshing now. */
    private val isRefreshing: () -> Boolean,
    /** Asks the list to refresh. */
    private val onRefresh: () -> Unit,
    /** The time the pauses between scrolls are counted by. */
    private val nowMillis: () -> Long
) : NestedScrollConnection {

    /** The running way back of the indicator. */
    private var settleJob: Job? = null

    /** Waits for the pause that lets a pull without an end of gesture go. */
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

    /** Moves the indicator by what [take] takes of a scroll and gives that part back to the list as used. */
    private fun move(take: () -> Float): Offset {
        settleJob?.cancel()
        val taken = take()
        pullFraction.floatValue = tracker.fraction
        scheduleIdleRelease()

        return Offset(0f, taken)
    }

    /** Lets the pull go after a pause, where the gesture has no end of its own. */
    private fun scheduleIdleRelease() {
        idleJob?.cancel()

        if (tracker.isReleasedOnIdle) {
            idleJob = scope.launch {
                delay(tracker.idleMillis)
                if (tracker.isIdle(nowMillis())) release()
            }
        }
    }

    /** Ends the pull, unless the indicator is already on its way back. */
    private fun release() {
        idleJob?.cancel()

        val isSettling = settleJob?.isActive == true

        if (!isSettling && tracker.distance > 0f) finishPull()
    }

    /** Asks for a refresh if the pull was long enough and leads the indicator back. */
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

    /** Moves the indicator smoothly to the [target] share of the threshold. */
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