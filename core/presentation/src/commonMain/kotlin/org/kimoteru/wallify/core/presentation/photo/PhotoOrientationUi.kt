package org.kimoteru.wallify.core.presentation.photo

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.StringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.icon.IconCropLandscape
import org.kimoteru.wallify.core.designsystem.theme.icon.IconCropPortrait
import org.kimoteru.wallify.core.designsystem.theme.icon.IconCropSquare
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.orientation_landscape
import org.kimoteru.wallify.core.resources.generated.resources.orientation_portrait
import org.kimoteru.wallify.core.resources.generated.resources.orientation_squarish

/** The orientation of a phone screen comes first: the app is made for it. */
enum class PhotoOrientationUi(
    internal val domain: PhotoOrientation,
    val label: StringResource
) {
    Portrait(PhotoOrientation.Portrait, Res.string.orientation_portrait),
    Landscape(PhotoOrientation.Landscape, Res.string.orientation_landscape),
    Squarish(PhotoOrientation.Squarish, Res.string.orientation_squarish)
}

fun PhotoOrientationUi.toDomain(): PhotoOrientation = domain

fun PhotoOrientation.toPresentation(): PhotoOrientationUi = PhotoOrientationUi.entries.first { it.domain == this }

@Composable
fun IconOrientation(
    modifier: Modifier = Modifier,
    orientation: PhotoOrientationUi,
    tint: Color = AppTheme.color.text.title
) {
    when (orientation) {
        PhotoOrientationUi.Portrait -> IconCropPortrait(modifier = modifier, tint = tint)
        PhotoOrientationUi.Landscape -> IconCropLandscape(modifier = modifier, tint = tint)
        PhotoOrientationUi.Squarish -> IconCropSquare(modifier = modifier, tint = tint)
    }
}