package org.kimoteru.wallify.feature.feed.presentation.ui.utils

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.paging.compose.LazyPagingItems
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.adaptive.WindowType
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberWindowType
import org.kimoteru.wallify.core.designsystem.ui.paging.keyAt
import org.kimoteru.wallify.core.designsystem.ui.shimmer.ShimmerBox
import org.kimoteru.wallify.core.presentation.topic.TopicCardUi
import org.kimoteru.wallify.core.presentation.topic.TopicTile
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiEvent

/** Topics beside the photo of the day on a wide window: whole rows of both two and three columns. */
private const val TOPIC_COUNT = 6

/** The first topics as equal tiles that fill the place beside the photo of the day. */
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
                MosaicRow(
                    modifier = Modifier.weight(1f),
                    cards = row.map { index -> topics[index] },
                    obtainEvent = obtainEvent
                )
            }
        }
    }
}

/** One row of the mosaic, its tiles share the width. */
@Composable
private fun MosaicRow(
    modifier: Modifier = Modifier,
    cards: List<TopicCardUi?>,
    obtainEvent: (UiEvent) -> Unit
) {
    val appSize = AppTheme.size

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(appSize.photoGrid.spacing)
    ) {
        cards.forEach { card ->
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

/** The topics as a strip that scrolls, where there is no place beside the photo of the day. */
@Composable
internal fun TopicRow(
    topics: LazyPagingItems<TopicCardUi>,
    obtainEvent: (UiEvent) -> Unit
) {
    val appSize = AppTheme.size

    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(appSize.photoGrid.spacing)
    ) {
        items(
            count = topics.itemCount.takeIf { it > 0 } ?: PLACEHOLDER_TILES,
            key = { index -> if (topics.itemCount > 0) topics.keyAt(index) { it.slug } else index }
        ) { index ->
            TopicItem(
                modifier = Modifier.size(appSize.showcase.topic),
                card = if (topics.itemCount > 0) topics[index] else null,
                obtainEvent = obtainEvent
            )
        }
    }
}

/** The tile of a topic; a shimmer until its [card] is loaded. */
@Composable
private fun TopicItem(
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