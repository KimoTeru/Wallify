package org.kimoteru.wallify.feature.feed.presentation.ui.utils

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.paging.compose.LazyPagingItems
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.paging.keyAt
import org.kimoteru.wallify.core.designsystem.ui.shimmer.ShimmerBox
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.core.presentation.collection.CollectionTile
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiEvent

/** The collections of the photo service as a strip that scrolls; shimmers while they are being loaded. */
@Composable
internal fun CollectionRow(
    collections: LazyPagingItems<CollectionCardUi>,
    obtainEvent: (UiEvent) -> Unit
) {
    val appSize = AppTheme.size

    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(appSize.photoGrid.spacing)
    ) {
        items(
            count = collections.itemCount.takeIf { it > 0 } ?: PLACEHOLDER_TILES,
            key = { index -> if (collections.itemCount > 0) collections.keyAt(index) { it.id } else index }
        ) { index ->
            val tileModifier = Modifier.size(appSize.showcase.collection)
            val card = if (collections.itemCount > 0) collections[index] else null

            if (card == null) {
                ShimmerBox(modifier = tileModifier, shape = RectangleShape)
            } else {
                CollectionTile(
                    modifier = tileModifier,
                    card = card,
                    onClick = { obtainEvent(UiEvent.OpenCollection(card.id)) }
                )
            }
        }
    }
}