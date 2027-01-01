package org.kimoteru.wallify.core.presentation.collection

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.click.PRESSED_CARD_SCALE
import org.kimoteru.wallify.core.designsystem.ui.click.debouncedClickable
import org.kimoteru.wallify.core.designsystem.ui.image.CachedAsyncImage
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIfNotNull
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.profile_collection_photos

/** `null` [aspectRatio] leaves the height to the [modifier]. */
@Composable
fun CollectionCard(
    modifier: Modifier = Modifier,
    card: CollectionCardUi,
    aspectRatio: Float? = AppTheme.ratio.image.landscape,
    onClick: () -> Unit
) {
    val appColor = AppTheme.color
    val appTypography = AppTheme.typography

    CoverTile(
        modifier = modifier
            .fillMaxWidth()
            .applyIfNotNull { aspectRatio?.let { ratio -> aspectRatio(ratio) } },
        coverUrl = card.coverUrl,
        onClick = onClick
    ) {
        Text(
            text = card.title,
            style = appTypography.h6.semiBold,
            color = appColor.basic.white,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Text(
            text = stringResource(Res.string.profile_collection_photos, card.totalPhotos),
            style = appTypography.h8.medium,
            color = appColor.basic.white
        )
    }
}

/** A tappable cover with its [caption] on a shade at the bottom. */
@Composable
fun CoverTile(
    modifier: Modifier = Modifier,
    coverUrl: String?,
    onClick: () -> Unit,
    caption: @Composable ColumnScope.() -> Unit
) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appGradient = AppTheme.gradient

    Box(
        modifier = modifier
            .clipToBounds()
            .background(appColor.glass.sub)
            .debouncedClickable(role = Role.Button, pressedScale = PRESSED_CARD_SCALE, onClick = onClick)
    ) {
        CachedAsyncImage(
            modifier = Modifier.fillMaxSize(),
            model = coverUrl
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(Brush.verticalGradient(appGradient.blackOverlayGradient))
                .padding(appPadding.mediumSpecial),
            content = caption
        )
    }
}