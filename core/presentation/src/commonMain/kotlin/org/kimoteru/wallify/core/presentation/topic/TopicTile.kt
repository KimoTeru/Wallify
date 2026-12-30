package org.kimoteru.wallify.core.presentation.topic

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.click.PRESSED_CARD_SCALE
import org.kimoteru.wallify.core.designsystem.ui.click.debouncedClickable
import org.kimoteru.wallify.core.designsystem.ui.image.CachedAsyncImage
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.topic.Topic
import org.kimoteru.wallify.core.presentation.photo.forQuality

/** A longer title is cut, so it does not cover the cover. */
private const val TITLE_MAX_LINES = 2

/** A topic ready to draw: the logic of the screen picks the address of the cover for its quality. */
@Immutable
data class TopicCardUi(
    val slug: String,
    val title: String,
    val coverUrl: String?
)

/** The card of the topic with the cover of [quality]. */
fun Topic.toCardUi(quality: ImageQuality): TopicCardUi = TopicCardUi(
    slug = slug,
    title = title,
    coverUrl = coverPhoto?.urls?.forQuality(quality)
)

/** Piece of a mosaic with a topic: its cover with the title over the bottom edge. The place gives the size. */
@Composable
fun TopicTile(
    modifier: Modifier = Modifier,
    card: TopicCardUi,
    onClick: () -> Unit
) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appGradient = AppTheme.gradient
    val appTypography = AppTheme.typography

    Box(
        modifier = modifier
            .clipToBounds()
            .background(appColor.glass.sub)
            .debouncedClickable(role = Role.Button, pressedScale = PRESSED_CARD_SCALE, onClick = onClick)
    ) {
        CachedAsyncImage(
            modifier = Modifier.fillMaxSize(),
            model = card.coverUrl
        )

        Text(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(Brush.verticalGradient(appGradient.blackOverlayGradient))
                .padding(appPadding.mediumSpecial),
            text = card.title,
            style = appTypography.h6.semiBold,
            color = appColor.basic.white,
            maxLines = TITLE_MAX_LINES,
            overflow = TextOverflow.Ellipsis
        )
    }
}