package org.kimoteru.wallify.core.designsystem.ui.photo

import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridItemScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import kotlin.time.TimeSource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.entering

/** The wait between two cards of a cascade. */
private const val CASCADE_STEP_MILLIS = 40L

/** The longest wait of the last card: a longer cascade looks like slow loading. */
private const val CASCADE_MAX_DELAY_MILLIS = 320L

/** The moment the entrances are counted from. */
private val clock = TimeSource.Monotonic.markNow()

/** Keeps the last card seen through a rotation, so seen cards do not enter again. */
private val EntranceSaver = Saver<EntranceTracker, Int>(
    save = { tracker -> tracker.lastIndex },
    restore = { lastIndex -> EntranceTracker(lastIndex, CASCADE_STEP_MILLIS, CASCADE_MAX_DELAY_MILLIS) }
)

/** Cascade of the grid the item is in; set by [PhotoGridLayout]. */
internal val LocalEntranceTracker = compositionLocalOf<EntranceTracker?> { null }

/** The cascade of the list that [state] scrolls: another list has another state and starts its own. */
@Composable
internal fun rememberEntranceTracker(state: LazyStaggeredGridState): EntranceTracker =
    rememberSaveable(state, saver = EntranceSaver) {
        EntranceTracker(
            lastIndex = -1,
            stepMillis = CASCADE_STEP_MILLIS,
            maxDelayMillis = CASCADE_MAX_DELAY_MILLIS
        )
    }

/**
 * A card of a list. When the list opens, its cards rise into their places one after another; a card the user scrolls to
 * and one put into a list already shown (a refresh) fade in, and one that leaves fades out. [index] is `null` for a
 * placeholder: it does not enter, the card in its place will. The change of a place is not animated: while the window
 * is resized every card moves on every frame and would lag behind its edge.
 */
@Composable
fun LazyStaggeredGridItemScope.EnteringItem(
    index: Int?,
    content: @Composable () -> Unit
) {
    val appDurationAnim = AppTheme.durationAnim

    val tracker = LocalEntranceTracker.current
    val entrance = remember(tracker, index == null) {
        index?.let { tracker?.enter(it, nowMillis = clock.elapsedNow().inWholeMilliseconds) }
    }

    // The grid gives a card its width as the minimum one, and the box hands it over.
    Box(
        modifier = Modifier
            .animateItem(
                // A new card has its own entrance: with both of them it would fade in twice.
                fadeInSpec = if (entrance == null) tween(appDurationAnim.small) else null,
                placementSpec = null,
                fadeOutSpec = tween(appDurationAnim.small)
            )
            .entering(delayMillis = entrance?.delayMillis?.toInt(), isRising = entrance?.isRising == true),
        propagateMinConstraints = true
    ) {
        content()
    }
}