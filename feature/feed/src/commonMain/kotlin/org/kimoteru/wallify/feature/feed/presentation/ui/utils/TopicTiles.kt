package org.kimoteru.wallify.feature.feed.presentation.ui.utils

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.style.TextOverflow
import androidx.paging.compose.LazyPagingItems
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.icon.IconChevronRight
import org.kimoteru.wallify.core.designsystem.ui.adaptive.WindowType
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberWindowType
import org.kimoteru.wallify.core.designsystem.ui.shimmer.ShimmerBox
import org.kimoteru.wallify.core.presentation.collection.CoverTile
import org.kimoteru.wallify.core.presentation.topic.TopicCardUi
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.feed_all_topics
import org.kimoteru.wallify.core.resources.generated.resources.feed_fewer_topics
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiEvent

/** Tiles beside the photo of the day on a wide window: whole rows of both two and three columns. */
private const val MOSAIC_TILES = 6

private const val EXPAND_DEGREES = 90f

/** A longer title is cut, so it does not cover the cover. */
private const val TITLE_MAX_LINES = 2

/** The last tile unfolds the other topics in [TopicsUnderMosaic]. */
@Composable
internal fun TopicMosaic(
    modifier: Modifier = Modifier,
    topics: LazyPagingItems<TopicCardUi>,
    isExpanded: Boolean,
    obtainEvent: (UiEvent) -> Unit
) {
    val appSize = AppTheme.size

    val hasMore = topics.itemCount > MOSAIC_TILES
    val count = topics.itemCount.coerceAtMost(MOSAIC_TILES)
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
                    row.forEach { index ->
                        val tileModifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()

                        if (hasMore && index == MOSAIC_TILES - 1) {
                            ToggleTopicsTile(tileModifier, isExpanded, obtainEvent)
                        } else {
                            TopicItem(modifier = tileModifier, card = topics[index], obtainEvent = obtainEvent)
                        }
                    }
                }
            }
        }
    }
}

/** The topics that [TopicMosaic] has no room for. */
@Composable
internal fun TopicsUnderMosaic(
    topics: LazyPagingItems<TopicCardUi>,
    obtainEvent: (UiEvent) -> Unit
) {
    val appSize = AppTheme.size

    val firstIndex = MOSAIC_TILES - 1

    TileGrid(
        count = if (topics.itemCount > MOSAIC_TILES) topics.itemCount - firstIndex else 0,
        inRow = rememberTilesInRow(minTileWidth = appSize.showcase.topic.width),
        tileHeight = appSize.showcase.topic.height
    ) { modifier, index ->
        TopicItem(modifier = modifier, card = topics[firstIndex + index], obtainEvent = obtainEvent)
    }
}

/** One row until it is unfolded. The tile that does it keeps its place, so the next press folds the topics back. */
@Composable
internal fun TopicRows(
    topics: LazyPagingItems<TopicCardUi>,
    isExpanded: Boolean,
    obtainEvent: (UiEvent) -> Unit
) {
    val appSize = AppTheme.size

    val inRow = rememberTilesInRow(minTileWidth = appSize.showcase.topic.width)
    val hasMore = topics.itemCount > inRow
    val isLoaded = topics.itemCount > 0
    val toggleIndex = inRow - 1

    TileGrid(
        count = when {
            hasMore && isExpanded -> topics.itemCount + 1
            hasMore || !isLoaded -> inRow
            else -> topics.itemCount
        },
        inRow = inRow,
        tileHeight = appSize.showcase.topic.height
    ) { modifier, index ->
        if (hasMore && index == toggleIndex) {
            ToggleTopicsTile(modifier, isExpanded, obtainEvent)
        } else {
            val topicIndex = if (index > toggleIndex) index - 1 else index

            TopicItem(
                modifier = modifier,
                card = if (isLoaded) topics[topicIndex] else null,
                obtainEvent = obtainEvent
            )
        }
    }
}

@Composable
private fun ToggleTopicsTile(
    modifier: Modifier = Modifier,
    isExpanded: Boolean,
    obtainEvent: (UiEvent) -> Unit
) {
    ActionTile(
        modifier = modifier,
        text = stringResource(if (isExpanded) Res.string.feed_fewer_topics else Res.string.feed_all_topics),
        icon = {
            IconChevronRight(modifier = Modifier.rotate(if (isExpanded) -EXPAND_DEGREES else EXPAND_DEGREES))
        },
        onClick = { obtainEvent(UiEvent.ToggleTopics) }
    )
}

@Composable
internal fun TopicItem(
    modifier: Modifier = Modifier,
    card: TopicCardUi?,
    obtainEvent: (UiEvent) -> Unit
) {
    val appColor = AppTheme.color
    val appTypography = AppTheme.typography

    if (card == null) {
        ShimmerBox(modifier = modifier, shape = RectangleShape)
    } else {
        CoverTile(
            modifier = modifier,
            coverUrl = card.coverUrl,
            onClick = { obtainEvent(UiEvent.OpenTopic(card.slug)) }
        ) {
            Text(
                text = card.title,
                style = appTypography.h6.semiBold,
                color = appColor.basic.white,
                maxLines = TITLE_MAX_LINES,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}