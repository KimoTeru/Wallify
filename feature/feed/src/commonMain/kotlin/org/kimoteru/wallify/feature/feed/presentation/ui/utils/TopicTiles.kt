package org.kimoteru.wallify.feature.feed.presentation.ui.utils

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.paging.compose.LazyPagingItems
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.adaptive.WindowType
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberWindowType
import org.kimoteru.wallify.core.designsystem.ui.shimmer.ShimmerBox
import org.kimoteru.wallify.core.presentation.topic.TopicCardUi
import org.kimoteru.wallify.core.presentation.topic.TopicTile
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiEvent

/** Topics beside the photo of the day on a wide window: whole rows of both two and three columns. */
private const val TOPIC_COUNT = 6

@Composable
internal fun TopicMosaic(
    modifier: Modifier = Modifier,
    topics: LazyPagingItems<TopicCardUi>,
    obtainEvent: (UiEvent) -> Unit
) {
    val appSize = AppTheme.size

    val count = topics.itemCount.coerceAtMost(TOPIC_COUNT)
    val columns = if (rememberWindowType() == WindowType.Expanded) {
        appSize.showcase.topicExpandedColumns
    } else {
        appSize.showcase.topicMediumColumns
    }

    if (count == 0) {
        ShimmerBox(modifier = modifier, shape = RectangleShape)
    } else {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(appSize.photoGrid.spacing)
        ) {
            // A shorter row shares the whole width too, so no hole is left in the mosaic.
            List(count) { index -> index }.chunked(columns).forEach { row ->
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(appSize.photoGrid.spacing)
                ) {
                    row.map { index -> topics[index] }.forEach { card ->
                        TopicItem(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            card = card,
                            obtainEvent = obtainEvent
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun TopicItem(
    modifier: Modifier = Modifier,
    card: TopicCardUi?,
    obtainEvent: (UiEvent) -> Unit
) {
    if (card == null) {
        ShimmerBox(modifier = modifier, shape = RectangleShape)
    } else {
        TopicTile(
            modifier = modifier,
            card = card,
            onClick = { obtainEvent(UiEvent.OpenTopic(card.slug)) }
        )
    }
}