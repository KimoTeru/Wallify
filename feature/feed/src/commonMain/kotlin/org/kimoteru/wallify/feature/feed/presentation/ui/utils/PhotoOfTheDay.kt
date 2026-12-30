package org.kimoteru.wallify.feature.feed.presentation.ui.utils

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.click.PRESSED_CARD_SCALE
import org.kimoteru.wallify.core.designsystem.ui.click.debouncedClickable
import org.kimoteru.wallify.core.designsystem.ui.image.ProgressiveAsyncImage
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIfNotNull
import org.kimoteru.wallify.core.designsystem.ui.shimmer.ShimmerBox
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.rememberPhotoFlightStart
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.feed_photo_of_the_day

/** How much of the scroll the photo of the day lags behind. */
private const val PARALLAX_SHARE = 0.35f

/** The big photo at the top of the feed; a shimmer until [card] is loaded. */
@Composable
internal fun PhotoOfTheDay(
    modifier: Modifier = Modifier,
    card: PhotoCardUi?,
    scrolledPx: () -> Int,
    contentPadding: PaddingValues,
    onSettled: () -> Unit,
    onClick: (photoId: String) -> Unit
) {
    if (card == null) {
        ShimmerBox(modifier = modifier, shape = RectangleShape)
    } else {
        PhotoOfTheDayCard(
            modifier = modifier,
            card = card,
            scrolledPx = scrolledPx,
            contentPadding = contentPadding,
            onSettled = onSettled,
            onClick = onClick
        )
    }
}

/** The loaded photo of the day: it moves slower than the feed, and a press flies it to its own screen. */
@Composable
private fun PhotoOfTheDayCard(
    modifier: Modifier = Modifier,
    card: PhotoCardUi,
    scrolledPx: () -> Int,
    contentPadding: PaddingValues,
    onSettled: () -> Unit,
    onClick: (photoId: String) -> Unit
) {
    val appMotion = AppTheme.motion

    val hasParallax = appMotion.isEnabledParallax
    // The photo goes up slower than the feed. What it uncovers is above the edge of the window by then.
    val parallaxPx = { height: Int -> if (hasParallax) scrolledPx().coerceAtMost(height) * PARALLAX_SHARE else 0f }
    var photoHeight by remember { mutableIntStateOf(0) }
    val flightStart = rememberPhotoFlightStart(card)

    Box(
        modifier = modifier
            .clipToBounds()
            .onSizeChanged { size -> photoHeight = size.height }
            .applyIfNotNull { flightStart.modifier }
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

        PhotoOfTheDayTitle(
            modifier = Modifier.align(Alignment.BottomStart),
            authorName = card.author?.name,
            contentPadding = contentPadding
        )
    }
}

/** The name of the block and the author over the darkened bottom of the photo. */
@Composable
private fun PhotoOfTheDayTitle(
    modifier: Modifier = Modifier,
    authorName: String?,
    contentPadding: PaddingValues
) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appGradient = AppTheme.gradient
    val appTypography = AppTheme.typography

    val layoutDirection = LocalLayoutDirection.current

    Column(
        modifier = modifier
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

        authorName?.let { name ->
            Text(
                text = name,
                style = appTypography.h6.medium,
                color = appColor.basic.white,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}