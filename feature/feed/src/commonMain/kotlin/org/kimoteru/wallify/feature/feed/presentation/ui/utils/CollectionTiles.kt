package org.kimoteru.wallify.feature.feed.presentation.ui.utils

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.RectangleShape
import androidx.paging.compose.LazyPagingItems
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.icon.IconChevronRight
import org.kimoteru.wallify.core.designsystem.ui.shimmer.ShimmerBox
import org.kimoteru.wallify.core.presentation.collection.CollectionCard
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.feed_all_collections
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiEvent

/** One row: there are thousands of collections, and the last tile leads to their own tab. */
@Composable
internal fun CollectionTiles(
    collections: LazyPagingItems<CollectionCardUi>,
    obtainEvent: (UiEvent) -> Unit
) {
    val appSize = AppTheme.size

    val inRow = rememberTilesInRow(minTileWidth = appSize.showcase.collection.width)
    val hasMore = collections.itemCount > inRow
    val isLoaded = collections.itemCount > 0

    TileGrid(
        count = if (isLoaded) collections.itemCount.coerceAtMost(inRow) else inRow,
        inRow = inRow,
        tileHeight = appSize.showcase.collection.height
    ) { modifier, index ->
        val isLast = index == inRow - 1
        val card = if (isLoaded) collections[index] else null

        when {
            hasMore && isLast -> ActionTile(
                modifier = modifier,
                text = stringResource(Res.string.feed_all_collections),
                icon = { IconChevronRight() },
                onClick = { obtainEvent(UiEvent.OpenCollections) }
            )

            card == null -> ShimmerBox(modifier = modifier, shape = RectangleShape)

            else -> CollectionCard(
                modifier = modifier,
                card = card,
                aspectRatio = null,
                onClick = { obtainEvent(UiEvent.OpenCollection(card.id)) }
            )
        }
    }
}