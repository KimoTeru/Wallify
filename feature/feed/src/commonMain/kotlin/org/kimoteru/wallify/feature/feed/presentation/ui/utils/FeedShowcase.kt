package org.kimoteru.wallify.feature.feed.presentation.ui.utils

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.paging.compose.LazyPagingItems
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.adaptive.WindowType
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberWindowType
import org.kimoteru.wallify.core.designsystem.ui.paging.KnownItems
import org.kimoteru.wallify.core.designsystem.ui.paging.isRefreshing
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.PhotoColorUi
import org.kimoteru.wallify.core.presentation.topic.TopicCardUi
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiEvent

/** How many shimmer tiles stand in a row of the showcase while its list is being loaded. */
internal const val PLACEHOLDER_TILES = 6

/** Share of the width the photo of the day takes on a wide window; the topics take the rest. */
private const val HERO_WEIGHT = 1.4f

/** What the rows of tiles of the showcase are filled with. */
internal data class ShowcaseTiles(
    /** The topics of the photo service. */
    val topics: LazyPagingItems<TopicCardUi>,
    /** The collections of the photo service. */
    val collections: LazyPagingItems<CollectionCardUi>,
    /** The colors a search can be opened with. */
    val colors: List<PhotoColorUi>
)

/** Everything over the endless feed: the photo of the day and the tiles of topics, colors and collections. */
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

        if (hasTopicRow) TopicRow(topics = tiles.topics, obtainEvent = obtainEvent)

        ColorRow(colors = tiles.colors, obtainEvent = obtainEvent)

        if (hasCollections) CollectionRow(collections = tiles.collections, obtainEvent = obtainEvent)
    }
}

/** The photo of the day and, when [mosaicTopics] is given, the topics beside it. */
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
        PhotoOfTheDay(
            modifier = Modifier
                .weight(HERO_WEIGHT)
                .fillMaxHeight(),
            card = photoOfTheDay,
            scrolledPx = scrolledPx,
            contentPadding = contentPadding,
            onSettled = onPhotoOfTheDaySettled,
            onClick = { id -> obtainEvent(UiEvent.OpenPhoto(id)) }
        )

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