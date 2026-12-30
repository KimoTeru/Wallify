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

private const val LETTERS_SHARE = 0.5f

private const val MIN_LETTERS_SHARE = 0.25f

private const val MAX_INITIALS_WIDTH_SHARE = 0.7f

/** The letters follow the [size] of the circle and not the font of the system, which the circle does not follow. */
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
            modifier = Modifier.widthIn(max = size * MAX_INITIALS_WIDTH_SHARE),
            text = initials,
            style = appTypography.h8.semiBold.copy(lineHeight = 1.em),
            color = appColor.text.title,
            autoSize = with(LocalDensity.current) {
                TextAutoSize.StepBased(
                    minFontSize = (size * MIN_LETTERS_SHARE).toSp(),
                    maxFontSize = (size * LETTERS_SHARE).toSp()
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