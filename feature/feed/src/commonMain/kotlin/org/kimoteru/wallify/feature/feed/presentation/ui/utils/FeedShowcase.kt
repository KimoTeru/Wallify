package org.kimoteru.wallify.feature.feed.presentation.ui.utils

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.paging.compose.LazyPagingItems
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.adaptive.WindowType
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberWindowType
import org.kimoteru.wallify.core.designsystem.ui.paging.KnownItems
import org.kimoteru.wallify.core.designsystem.ui.paging.isRefreshing
import org.kimoteru.wallify.core.designsystem.ui.paging.keyAt
import org.kimoteru.wallify.core.designsystem.ui.shimmer.ShimmerBox
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.PhotoColorUi
import org.kimoteru.wallify.core.presentation.topic.TopicCardUi
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiEvent

internal const val PLACEHOLDER_TILES = 6

private const val HERO_WEIGHT = 1.4f

internal data class ShowcaseTiles(
    val topics: LazyPagingItems<TopicCardUi>,
    val collections: LazyPagingItems<CollectionCardUi>,
    val colors: List<PhotoColorUi>
)

@Composable
internal fun Showcase(
    photos: LazyPagingItems<PhotoCardUi>,
    knownPhotos: KnownItems<PhotoCardUi>,
    tiles: ShowcaseTiles,
    scrolledPx: () -> Int,
    contentPadding: PaddingValues,
    onPhotoOfTheDaySettled: () -> Unit,
    obtainEvent: (UiEvent) -> Unit
) {
    val appSize = AppTheme.size

    val hasTopics = tiles.topics.itemCount > 0 || tiles.topics.isRefreshing
    val isWide = rememberWindowType() != WindowType.Compact
    val hasPhotoOfTheDay = photos.itemCount > 0 || photos.isRefreshing
    val hasTopicMosaic = isWide && hasTopics
    val hasTopicRow = hasTopics && !(isWide && hasPhotoOfTheDay)
    val hasCollections = tiles.collections.itemCount > 0 || tiles.collections.isRefreshing

    Column(verticalArrangement = Arrangement.spacedBy(appSize.photoGrid.spacing)) {
        if (hasPhotoOfTheDay) {
            HeroRow(
                photoOfTheDay = if (photos.itemCount > 0) knownPhotos.peek(0) else null,
                mosaicTopics = tiles.topics.takeIf { hasTopicMosaic },
                scrolledPx = scrolledPx,
                contentPadding = contentPadding,
                onPhotoOfTheDaySettled = onPhotoOfTheDaySettled,
                obtainEvent = obtainEvent
            )
        } else {
            // Without the photo the first tiles would lie under the search.
            Spacer(Modifier.height(contentPadding.calculateTopPadding()))
        }

        if (hasTopicRow) {
            val topics = tiles.topics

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

        ColorRow(colors = tiles.colors, obtainEvent = obtainEvent)

        if (hasCollections) CollectionRow(collections = tiles.collections, obtainEvent = obtainEvent)
    }
}

@Composable
private fun HeroRow(
    photoOfTheDay: PhotoCardUi?,
    mosaicTopics: LazyPagingItems<TopicCardUi>?,
    scrolledPx: () -> Int,
    contentPadding: PaddingValues,
    onPhotoOfTheDaySettled: () -> Unit,
    obtainEvent: (UiEvent) -> Unit
) {
    val appSize = AppTheme.size

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(rememberHeroHeight()),
        horizontalArrangement = Arrangement.spacedBy(appSize.photoGrid.spacing)
    ) {
        val photoModifier = Modifier
            .weight(HERO_WEIGHT)
            .fillMaxHeight()

        if (photoOfTheDay == null) {
            ShimmerBox(modifier = photoModifier, shape = RectangleShape)
        } else {
            PhotoOfTheDayCard(
                modifier = photoModifier,
                card = photoOfTheDay,
                scrolledPx = scrolledPx,
                contentPadding = contentPadding,
                onSettled = onPhotoOfTheDaySettled,
                onClick = { obtainEvent(UiEvent.OpenPhoto(photoOfTheDay)) }
            )
        }

        mosaicTopics?.let { topics ->
            TopicMosaic(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                topics = topics,
                obtainEvent = obtainEvent
            )
        }
    }
}

/** A share of the window, so the first photos of the feed are seen under it on a phone and on a desktop. */
@Composable
private fun rememberHeroHeight(): Dp {
    val appShowcase = AppTheme.size.showcase

    val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }

    return (windowHeight * appShowcase.heroShare).coerceIn(appShowcase.heroMinHeight, appShowcase.heroMaxHeight)
}