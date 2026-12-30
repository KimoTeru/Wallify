package org.kimoteru.wallify.core.designsystem.ui.avatar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.em
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLevel
import org.kimoteru.wallify.core.designsystem.ui.glass.glassSurface
import org.kimoteru.wallify.core.designsystem.ui.image.CachedAsyncImage

/** Shares of the avatar: the letters are half of it, and a wide pair (`WM`) gets smaller to stay inside the circle. */
private const val LETTERS = 0.5f

/** The letters are never smaller than this share of the circle. */
private const val SMALLEST_LETTERS = 0.25f

/** The share of the circle the initials may take in width. */
private const val WIDEST_INITIALS = 0.7f

/**
 * Round profile picture; shows [initials] while there is no [imageUrl] or the image is loading. The initials come
 * ready from the logic of the screen (`AvatarUi` of `core:presentation`): the avatar computes nothing. The letters
 * follow the [size] of the circle and not the font of the system, which the circle does not follow either.
 */
@Composable
fun UserAvatar(
    modifier: Modifier = Modifier,
    imageUrl: String?,
    initials: String,
    size: Dp = AppTheme.size.avatar.medium
) {
    val appColor = AppTheme.color
    val appTypography = AppTheme.typography

    Box(
        modifier = modifier
            .size(size)
            .glassSurface(GlassLevel.Elevated, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            modifier = Modifier.widthIn(max = size * WIDEST_INITIALS),
            text = initials,
            style = appTypography.h8.semiBold.copy(lineHeight = 1.em),
            color = appColor.text.title,
            autoSize = with(LocalDensity.current) {
                TextAutoSize.StepBased(
                    minFontSize = (size * SMALLEST_LETTERS).toSp(),
                    maxFontSize = (size * LETTERS).toSp()
                )
            },
            maxLines = 1,
            softWrap = false
        )

        CachedAsyncImage(
            modifier = Modifier.size(size),
            model = imageUrl
        )
    }
}