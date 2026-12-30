package org.kimoteru.wallify.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle

/** A text style of the scale in another color. */
fun TextStyle.withColor(color: Color) = this.copy(color = color)

/** A color of the theme made translucent by an alpha token. */
fun Color.withAlpha(alpha: Float) = this.copy(alpha = alpha)