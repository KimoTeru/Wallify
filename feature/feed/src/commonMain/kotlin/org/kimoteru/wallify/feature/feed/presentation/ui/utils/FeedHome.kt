package org.kimoteru.wallify.feature.feed.presentation.ui.utils

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.adaptive.WindowType
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberWindowType
import org.kimoteru.wallify.core.designsystem.ui.click.PRESSED_CARD_SCALE
import org.kimoteru.wallify.core.designsystem.ui.click.debouncedClickable
import org.kimoteru.wallify.core.designsystem.ui.glass.scrolledPx
import org.kimoteru.wallify.core.designsystem.ui.image.ProgressiveAsyncImage
import org.kimoteru.wallify.core.designsystem.ui.paging.isRefreshing
import org.kimoteru.wallify.core.designsystem.ui.paging.keyAt
import org.kimoteru.wallify.core.designsystem.ui.paging.rememberKnownItems
import org.kimoteru.wallify.core.designsystem.ui.photo.LocalPhotoGridMode
import org.kimoteru.wallify.core.designsystem.ui.shimmer.ShimmerBox
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.core.presentation.collection.CollectionTile
import org.kimoteru.wallify.core.presentation.photo.HeaderPhotoGrid
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.PhotoColorTile
import org.kimoteru.wallify.core.presentation.photo.PhotoColorUi
import org.kimoteru.wallify.core.presentation.photo.photoItems
import org.kimoteru.wallify.core.presentation.photo.rememberPhotoFlightStart
import org.kimoteru.wallify.core.presentation.photo.statusItems
import org.kimoteru.wallify.core.presentation.photo.toDomain
import org.kimoteru.wallify.core.presentation.topic.TopicCardUi
import org.kimoteru.wallify.core.presentation.topic.TopicTile
import org.kimoteru.wallify.core.presentation.ui.ReportContentShown
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_photos_empty
import org.kimoteru.wallify.core.resources.generated.resources.feed_photo_of_the_day
import org.kimoteru.wallify.feature.feed.presentation.components.FeedComponent
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiEvent
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiState

private const val PLACEHOLDER_TILES = 6

/** The first photo of the editorial feed is the photo of the day: a photo of its own would cost one more request. */
private const val HERO_COUNT = 1

/** Topics beside the photo of the day on a wide window: whole rows of both two and three columns. */
private const val TOPIC_COUNT = 6

/** Share of the width the photo of the day takes there; the topics take the rest. */
private const val HERO_WEIGHT = 1.4f

/** How much of the scroll the photo of the day lags behind. */
private const val PARALLAX_SHARE = 0.35f

/**
 * One mosaic from edge to edge: the photo of the day, the topics, the colors and the collections of the photo service,
 * then the endless feed. The search floats over the photo.
 */
@Composable
internal fun FeedHome(
    uiState: UiState,
    component: FeedComponent,
    state: LazyStaggeredGridState,
    contentPadding: PaddingValues,
    obtainEvent: (UiEvent) -> Unit
) {
    val photos = component.photos.collectAsLazyPagingItems()
    val knownPhotos = rememberKnownItems(photos) { card -> card.id }
    val topics = component.topics.collectAsLazyPagingItems()
    val showcase = component.showcase.collectAsLazyPagingItems()
    val mode = LocalPhotoGridMode.current
    val emptyText = stringResource(Res.string.common_photos_empty)

    // The first thing the user sees after the splash is the photo of the day, not its color. A failed one is not
    // waited for.
    var isPhotoOfTheDaySettled by remember { mutableStateOf(false) }
    ReportContentShown { isPhotoOfTheDaySettled || (photos.itemCount == 0 && !photos.isRefreshing) }

    HeaderPhotoGrid(
        modifier = Modifier.fillMaxSize(),
        paging = photos,
        state = state,
        contentPadding = contentPadding,
        refreshRetries = uiState.listRetries,
        onRefreshError = { list, error, hasItems ->
            obtainEvent(UiEvent.ListRefreshError(list, error, hasItems))
        },
        onRefreshRetried = { list -> obtainEvent(UiEvent.ListRefreshRetried(list)) },
        mode = mode,
        isHeaderEdgeToEdge = true,
        header = {
            Showcase(
                uiState = uiState,
                photoOfTheDay = if (photos.itemCount > 0) knownPhotos.peek(0) else null,
                hasPhotoOfTheDay = photos.itemCount > 0 || photos.isRefreshing,
                scrolledPx = { state.scrolledPx() },
                topics = topics,
                collections = showcase,
                contentPadding = contentPadding,
                onPhotoOfTheDaySettled = { isPhotoOfTheDaySettled = true },
                obtainEvent = obtainEvent
            )
        }
    ) {
        photoItems(
            photos = knownPhotos,
            mode = mode,
            skip = HERO_COUNT,
            onOpen = { id -> obtainEvent(UiEvent.OpenPhoto(id)) }
        )
        statusItems(
            paging = photos,
            emptyText = emptyText,
            mode = mode,
            onRetry = { photos.retry() }
        )
    }
}

@Composable
private fun Showcase(
    uiState: UiState,
    photoOfTheDay: PhotoCardUi?,
    hasPhotoOfTheDay: Boolean,
    scrolledPx: () -> Int,
    topics: LazyPagingItems<TopicCardUi>,
    collections: LazyPagingItems<CollectionCardUi>,
    contentPadding: PaddingValues,
    onPhotoOfTheDaySettled: () -> Unit,
    obtainEvent: (UiEvent) -> Unit
) {
    val appSize = AppTheme.size

    val gap = appSize.photoGrid.spacing
    val hasTopics = topics.itemCount > 0 || topics.isRefreshing
    val isWide = rememberWindowType() != WindowType.Compact

    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        if (hasPhotoOfTheDay) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(rememberHeroHeight()),
                horizontalArrangement = Arrangement.spacedBy(gap)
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

                if (isWide && hasTopics) {
                    TopicMosaic(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        topics = topics,
                        obtainEvent = obtainEvent
                    )
                }
            }
        } else {
            // Without the photo the first tiles would lie under the search.
            Spacer(Modifier.height(contentPadding.calculateTopPadding()))
        }

        if (hasTopics && !(isWide && hasPhotoOfTheDay)) TopicRow(topics = topics, obtainEvent = obtainEvent)

        ColorRow(colors = uiState.colors, obtainEvent = obtainEvent)

        if (collections.itemCount > 0 || collections.isRefreshing) {
            CollectionRow(collections = collections, obtainEvent = obtainEvent)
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

@Composable
private fun PhotoOfTheDay(
    modifier: Modifier = Modifier,
    card: PhotoCardUi?,
    scrolledPx: () -> Int,
    contentPadding: PaddingValues,
    onSettled: () -> Unit,
    onClick: (photoId: String) -> Unit
) {
    val appColor = AppTheme.color
    val appGradient = AppTheme.gradient
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    if (card == null) {
        ShimmerBox(modifier = modifier, shape = RectangleShape)
        return
    }

    val layoutDirection = LocalLayoutDirection.current
    val hasParallax = AppTheme.motion.parallax
    // The photo goes up slower than the feed. What it uncovers is above the edge of the window by then.
    val parallaxPx = { height: Int -> if (hasParallax) scrolledPx().coerceAtMost(height) * PARALLAX_SHARE else 0f }
    var photoHeight by remember { mutableIntStateOf(0) }
    val flightStart = rememberPhotoFlightStart(card)

    Box(
        modifier = modifier
            .clipToBounds()
            .onSizeChanged { size -> photoHeight = size.height }
            .then(flightStart.modifier)
            .debouncedClickable(
                role = Role.Button,
                pressedScale = PRESSED_CARD_SCALE,
                onClick = {
                    flightStart.begin(pictureShift = Offset(x = 0f, y = parallaxPx(photoHeight)))
                    onClick(card.id)
                }
            )
    ) {
        ProgressiveAsyncImage(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationY = parallaxPx(size.height.toInt()) },
            color = card.colorArgb?.let(::Color),
            lowUrl = card.lowImageUrl,
            highUrl = card.largeImageUrl ?: card.imageUrl,
            onSettled = onSettled
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(Brush.verticalGradient(appGradient.blackOverlayGradient))
                .padding(
                    start = contentPadding.calculateStartPadding(layoutDirection),
                    top = appPadding.largeExtra,
                    end = contentPadding.calculateEndPadding(layoutDirection),
                    bottom = appPadding.medium
                )
        ) {
            Text(
                text = stringResource(Res.string.feed_photo_of_the_day),
                style = appTypography.h2.bold,
                color = appColor.basic.white
            )

            card.author?.let { author ->
                Text(
                    text = author.name,
                    style = appTypography.h6.medium,
                    color = appColor.basic.white,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** The first topics as equal tiles that fill the place beside the photo of the day. */
@Composable
private fun TopicMosaic(
    modifier: Modifier = Modifier,
    topics: LazyPagingItems<TopicCardUi>,
    obtainEvent: (UiEvent) -> Unit
) {
    val appSize = AppTheme.size

    val gap = appSize.photoGrid.spacing
    val count = topics.itemCount.coerceAtMost(TOPIC_COUNT)
    val columns = if (rememberWindowType() == WindowType.Expanded) {
        appSize.showcase.topicExpandedColumns
    } else {
        appSize.showcase.topicMediumColumns
    }

    if (count == 0) {
        ShimmerBox(modifier = modifier, shape = RectangleShape)
        return
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(gap)
    ) {
        // A shorter row shares the whole width too, so no hole is left in the mosaic.
        List(count) { index -> index }.chunked(columns).forEach { row ->
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap)
            ) {
                row.forEach { index ->
                    TopicItem(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        card = topics[index],
                        obtainEvent = obtainEvent
                    )
                }
            }
        }
    }
}

@Composable
private fun TopicRow(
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

/** A strip of all the colors: they share a wide window, on a phone the strip scrolls. */
@Composable
private fun ColorRow(
    colors: List<PhotoColorUi>,
    obtainEvent: (UiEvent) -> Unit
) {
    val appSize = AppTheme.size

    val spacing = Arrangement.spacedBy(appSize.photoGrid.spacing)

    if (rememberWindowType() == WindowType.Compact) {
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = spacing
        ) {
            items(items = colors, key = { color -> color.name }) { color ->
                PhotoColorTile(
                    modifier = Modifier.size(appSize.showcase.color),
                    color = color,
                    onClick = { obtainEvent(UiEvent.OpenColor(color.toDomain())) }
                )
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(appSize.showcase.color),
            horizontalArrangement = spacing
        ) {
            colors.forEach { color ->
                PhotoColorTile(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    color = color,
                    onClick = { obtainEvent(UiEvent.OpenColor(color.toDomain())) }
                )
            }
        }
    }
}

@Composable
private fun CollectionRow(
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