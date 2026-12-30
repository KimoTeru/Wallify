package org.kimoteru.wallify.feature.topics.presentation.ui.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.paging.compose.LazyPagingItems
import org.kimoteru.wallify.core.designsystem.ui.paging.RefreshErrorEffect
import org.kimoteru.wallify.core.model.topic.Topic
import org.kimoteru.wallify.feature.topics.presentation.ui.TopicsContract.UiEvent

/** Tells the logic what only the drawn list of topics knows: its failed refresh and its first topic. */
@Composable
internal fun TopicsEffects(
    topics: LazyPagingItems<Topic>,
    listRetries: Set<Long>,
    obtainEvent: (UiEvent) -> Unit
) {
    // A list already on screen that failed to refresh stays, the failure goes to the snackbar with a repeat.
    RefreshErrorEffect(
        paging = topics,
        retryLists = listRetries,
        onChange = { listKey, error, hasItems ->
            obtainEvent(UiEvent.ListRefreshError(listKey, error, hasItems))
        },
        onRetried = { listKey -> obtainEvent(UiEvent.ListRefreshRetried(listKey)) }
    )

    // `peek` reads one item without copying the list (`itemSnapshotList` copies all of it on every composition) and
    // without asking for the next page.
    val firstSlug = if (topics.itemCount > 0) topics.peek(0)?.slug else null

    // A new callback must not restart the effect: the same first topic would be reported again.
    val currentObtainEvent by rememberUpdatedState(obtainEvent)

    LaunchedEffect(firstSlug) {
        firstSlug?.let { slug -> currentObtainEvent(UiEvent.FirstTopicShown(slug)) }
    }
}