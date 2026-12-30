package org.kimoteru.wallify.core.presentation.photo

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.compositions.PhotoColors
import org.kimoteru.wallify.core.designsystem.ui.glass.ColorSwatch
import org.kimoteru.wallify.core.designsystem.ui.glass.ColorTile
import org.kimoteru.wallify.core.model.photo.PhotoColor
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.color_black
import org.kimoteru.wallify.core.resources.generated.resources.color_black_and_white
import org.kimoteru.wallify.core.resources.generated.resources.color_blue
import org.kimoteru.wallify.core.resources.generated.resources.color_green
import org.kimoteru.wallify.core.resources.generated.resources.color_magenta
import org.kimoteru.wallify.core.resources.generated.resources.color_orange
import org.kimoteru.wallify.core.resources.generated.resources.color_purple
import org.kimoteru.wallify.core.resources.generated.resources.color_red
import org.kimoteru.wallify.core.resources.generated.resources.color_teal
import org.kimoteru.wallify.core.resources.generated.resources.color_white
import org.kimoteru.wallify.core.resources.generated.resources.color_yellow

/** Label of a photo color. */
enum class PhotoColorUi(
    internal val domain: PhotoColor,
    val label: StringResource
) {
    BlackAndWhite(PhotoColor.BlackAndWhite, Res.string.color_black_and_white),
    Black(PhotoColor.Black, Res.string.color_black),
    White(PhotoColor.White, Res.string.color_white),
    Yellow(PhotoColor.Yellow, Res.string.color_yellow),
    Orange(PhotoColor.Orange, Res.string.color_orange),
    Red(PhotoColor.Red, Res.string.color_red),
    Purple(PhotoColor.Purple, Res.string.color_purple),
    Magenta(PhotoColor.Magenta, Res.string.color_magenta),
    Green(PhotoColor.Green, Res.string.color_green),
    Teal(PhotoColor.Teal, Res.string.color_teal),
    Blue(PhotoColor.Blue, Res.string.color_blue)
}

/** The color as a request takes it. */
fun PhotoColorUi.toDomain(): PhotoColor = domain

/** The paint of the theme that shows this color. */
private fun PhotoColorUi.sample(colors: PhotoColors): Color = when (this) {
    PhotoColorUi.BlackAndWhite, PhotoColorUi.Black -> colors.black
    PhotoColorUi.White -> colors.white
    PhotoColorUi.Yellow -> colors.yellow
    PhotoColorUi.Orange -> colors.orange
    PhotoColorUi.Red -> colors.red
    PhotoColorUi.Purple -> colors.purple
    PhotoColorUi.Magenta -> colors.magenta
    PhotoColorUi.Green -> colors.green
    PhotoColorUi.Teal -> colors.teal
    PhotoColorUi.Blue -> colors.blue
}

/** [PhotoColorUi.BlackAndWhite] is a half of each. */
private fun PhotoColorUi.secondSample(colors: PhotoColors): Color =
    if (this == PhotoColorUi.BlackAndWhite) colors.white else sample(colors)

/** The color as a choice among others. */
@Composable
fun PhotoColorSwatch(
    modifier: Modifier = Modifier,
    color: PhotoColorUi,
    selected: Boolean,
    onClick: () -> Unit
) {
    val appPhotoColor = AppTheme.color.photo

    ColorSwatch(
        modifier = modifier,
        color = color.sample(appPhotoColor),
        secondColor = color.secondSample(appPhotoColor),
        contentDescription = stringResource(color.label),
        selected = selected,
        onClick = onClick
    )
}

/** The color as a piece of a mosaic that opens photos of it. */
@Composable
fun PhotoColorTile(
    modifier: Modifier = Modifier,
    color: PhotoColorUi,
    onClick: () -> Unit
) {
    val appPhotoColor = AppTheme.color.photo

    ColorTile(
        modifier = modifier,
        color = color.sample(appPhotoColor),
        secondColor = color.secondSample(appPhotoColor),
        contentDescription = stringResource(color.label),
        onClick = onClick
    )
}

/** The color with its label, for the screen. */
fun PhotoColor.toPresentation(): PhotoColorUi = PhotoColorUi.entries.first { it.domain == this }