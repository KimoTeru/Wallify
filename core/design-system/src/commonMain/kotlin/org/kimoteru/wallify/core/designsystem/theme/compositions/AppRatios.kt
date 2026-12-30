package org.kimoteru.wallify.core.designsystem.theme.compositions

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * [card] holds fractions of a 360 dp reference screen width, for `Modifier.fillMaxWidth(fraction)`; [image] holds
 * aspect ratios, width / height.
 */
data class AppRatios(
    val card: CardRatio = CardRatio(),
    val image: ImageRatio = ImageRatio()
)

data class CardRatio(
    val width: Float = 160 / 360f
)

data class ImageRatio(
    val square: Float = 1f,
    val portrait: Float = 3 / 4f,
    val landscape: Float = 4 / 3f,
    val tall: Float = 9 / 16f,
    val wide: Float = 16 / 9f
)

val LocalRatios = staticCompositionLocalOf { AppRatios() }