package org.kimoteru.wallify.core.designsystem.ui.photo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.withAlpha
import org.kimoteru.wallify.core.designsystem.ui.avatar.UserAvatar
import org.kimoteru.wallify.core.designsystem.ui.click.PRESSED_CARD_SCALE
import org.kimoteru.wallify.core.designsystem.ui.click.debouncedClickable
import org.kimoteru.wallify.core.designsystem.ui.image.ProgressiveAsyncImage
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIf
import org.kimoteru.wallify.core.designsystem.ui.shimmer.ShimmerBox
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_photo

/** The tallest a card may be, width to height. */
private const val MIN_ASPECT_RATIO = 0.6f

/** The widest a card may be, width to height. */
private const val MAX_ASPECT_RATIO = 1.6f

/**
 * Piece of the photo mosaic: nothing but the photo. Every value comes ready
 * from the logic of the screen (`PhotoCardUi` of `core:presentation`): the card computes nothing while a list scrolls.
 * [colorArgb] is the dominant color of the photo (`0xFFRRGGBB`), shown first; then [lowImageUrl] (the smallest
 * version), then [imageUrl] (see [ProgressiveAsyncImage]).
 * The card takes the proportions of the photo ([aspectRatio], width / height; `null` is a square) in the masonry and
 * the list; extreme ones are limited, so one very tall or wide photo does not break the grid. Only the large cards of
 * the list have room for a pill with the author; elsewhere [authorName] names the card for a screen reader, and the
 * author is on the screen of the photo.
 */
@Composable
fun PhotoCard(
    modifier: Modifier = Modifier,
    imageUrl: String,
    lowImageUrl: String?,
    aspectRatio: Float?,
    colorArgb: Long?,
    authorName: String?,
    authorInitials: String?,
    authorAvatarUrl: String?,
    mode: PhotoGridMode = LocalPhotoGridMode.current,
    onClick: () -> Unit
) {
    val appRatio = AppTheme.ratio

    val isAuthorShown = authorName != null && mode == PhotoGridMode.List
    val photoDescription = authorName ?: stringResource(Res.string.common_photo)
    val cardRatio = when (mode) {
        PhotoGridMode.Grid -> appRatio.image.portrait
        PhotoGridMode.Masonry, PhotoGridMode.List -> aspectRatio ?: appRatio.image.square
    }

    Box(
        modifier = modifier
            .aspectRatio(cardRatio.coerceIn(MIN_ASPECT_RATIO, MAX_ASPECT_RATIO))
            .clipToBounds()
            // Without the pill the card has no text, and a screen reader would have nothing to say.
            .applyIf(!isAuthorShown) { semantics { contentDescription = photoDescription } }
            .debouncedClickable(role = Role.Button, pressedScale = PRESSED_CARD_SCALE, onClick = onClick)
    ) {
        ProgressiveAsyncImage(
            modifier = Modifier.fillMaxSize(),
            color = colorArgb?.let(::Color),
            lowUrl = lowImageUrl,
            highUrl = imageUrl
        )

        if (authorName != null && isAuthorShown) {
            AuthorPill(
                modifier = Modifier.align(Alignment.BottomStart),
                name = authorName,
                initials = authorInitials.orEmpty(),
                avatarUrl = authorAvatarUrl
            )
        }
    }
}

/** The author of a large card: the avatar and the name on a dark capsule, readable over any photo. */
@Composable
private fun AuthorPill(
    modifier: Modifier = Modifier,
    name: String,
    initials: String,
    avatarUrl: String?
) {
    val appSize = AppTheme.size
    val appAlpha = AppTheme.alpha
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    Row(
        modifier = modifier
            .padding(appPadding.mediumSpecial)
            .clip(CircleShape)
            .background(appColor.basic.dark.withAlpha(appAlpha.largeExtra))
            .padding(
                start = appPadding.smallExtra,
                top = appPadding.smallExtra,
                end = appPadding.mediumSpecial,
                bottom = appPadding.smallExtra
            ),
        horizontalArrangement = Arrangement.spacedBy(appPadding.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        UserAvatar(
            imageUrl = avatarUrl,
            initials = initials,
            size = appSize.avatar.small
        )

        Text(
            text = name,
            style = appTypography.h7.medium,
            color = appColor.basic.white,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Card-sized stand-in for an item of a paged list that is not loaded yet (the list from the database has `null`
 * items in place of unloaded ones). An item with no height would let a staggered grid place hundreds of them into
 * the visible area and load the whole list; the stand-in has the height of a card, so only the visible ones are
 * drawn. [aspectRatio] is the proportion of the real card when the list knows it, otherwise the default of the
 * current [PhotoGridMode].
 */
@Composable
fun PhotoCardPlaceholder(
    modifier: Modifier = Modifier,
    mode: PhotoGridMode = LocalPhotoGridMode.current,
    aspectRatio: Float? = null
) {
    val appRatio = AppTheme.ratio

    val tracker = LocalEntranceTracker.current
    SideEffect { tracker?.placeholdersShown() }

    val defaultRatio = when (mode) {
        PhotoGridMode.Grid -> appRatio.image.portrait
        PhotoGridMode.Masonry, PhotoGridMode.List -> appRatio.image.square
    }

    ShimmerBox(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio ?: defaultRatio),
        shape = RectangleShape
    )
}