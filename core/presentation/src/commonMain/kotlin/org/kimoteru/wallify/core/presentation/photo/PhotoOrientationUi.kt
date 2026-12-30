package org.kimoteru.wallify.core.presentation.photo

import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.StringResource
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.orientation_landscape
import org.kimoteru.wallify.core.resources.generated.resources.orientation_portrait
import org.kimoteru.wallify.core.resources.generated.resources.orientation_squarish

/** Label and icon of a photo orientation. The one of a phone screen comes first: the app is made for it. */
enum class PhotoOrientationUi(
    internal val domain: PhotoOrientation,
    val label: StringResource,
    val icon: ImageVector
) {
    Portrait(PhotoOrientation.Portrait, Res.string.orientation_portrait, AppIcons.CropPortrait),
    Landscape(PhotoOrientation.Landscape, Res.string.orientation_landscape, AppIcons.CropLandscape),
    Squarish(PhotoOrientation.Squarish, Res.string.orientation_squarish, AppIcons.CropSquare)
}

/** The orientation as a request takes it. */
fun PhotoOrientationUi.toDomain(): PhotoOrientation = domain

/** The orientation with its label and icon, for the screen. */
fun PhotoOrientation.toPresentation(): PhotoOrientationUi = PhotoOrientationUi.entries.first { it.domain == this }