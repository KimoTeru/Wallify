package org.kimoteru.wallify.core.designsystem.theme.compositions

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** A line keeps its whole height with the letters in the middle, as the text boxes of a mockup are measured. */
private val MockupLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None
)

/** The part every style of the scale shares: sizes in `sp`, the font, the color and the line box. */
private fun baseTextStyle(
    size: Int,
    lineHeight: Int,
    baseTextColor: Color,
    fontFamily: FontFamily,
    letterSpacing: TextUnit = TextUnit.Unspecified
) = TextStyle(
    fontSize = size.sp,
    fontFamily = fontFamily,
    lineHeight = lineHeight.sp,
    lineHeightStyle = MockupLineHeightStyle,
    letterSpacing = letterSpacing,
    color = baseTextColor
)

/** The text styles of the app, from the largest `h1` to the smallest `h8`. */
data class AppTypography(
    val baseTextColor: Color = AppColors.DarkColors.text.title,
    val fontFamily: FontFamily = FontFamily.SansSerif
) {
    /** 48 sp, the largest display text. */
    val h1 = TextStyles(baseTextStyle(48, 72, baseTextColor, fontFamily, (-0.035).em))

    /** 32 sp, the title of a screen. */
    val h2 = TextStyles(baseTextStyle(32, 44, baseTextColor, fontFamily, (-0.025).em))

    /** 24 sp, a headline such as the name of a user or of the app. */
    val h3 = TextStyles(baseTextStyle(24, 32, baseTextColor, fontFamily, (-0.015).em))

    /** 20 sp, the title of a section, a dialog or a sheet. */
    val h4 = TextStyles(baseTextStyle(20, 28, baseTextColor, fontFamily, (-0.01).em))

    /** 16 sp, the main text and the labels of buttons. */
    val h5 = TextStyles(baseTextStyle(16, 24, baseTextColor, fontFamily))

    /** 14 sp, secondary text and the text of fields. */
    val h6 = TextStyles(baseTextStyle(14, 20, baseTextColor, fontFamily))

    /** 12 sp, captions. */
    val h7 = TextStyles(baseTextStyle(12, 18, baseTextColor, fontFamily))

    /** 10 sp, the smallest marks. */
    val h8 = TextStyles(baseTextStyle(10, 16, baseTextColor, fontFamily))

    /** Micro labels and section headers; the text itself is uppercased by the caller. */
    val caps = TextStyles(baseTextStyle(11, 16, baseTextColor, fontFamily, 0.08.em))
}

/** One size of the scale in the four weights of the font. */
data class TextStyles(private val base: TextStyle) {
    /** Weight 400, for running text. */
    val regular = base.copy(fontWeight = FontWeight.Normal)

    /** Weight 500, for labels that stand out a little. */
    val medium = base.copy(fontWeight = FontWeight.Medium)

    /** Weight 600, for titles and buttons. */
    val semiBold = base.copy(fontWeight = FontWeight.SemiBold)

    /** Weight 700, the strongest accent. */
    val bold = base.copy(fontWeight = FontWeight.Bold)
}

/** For a number that changes in place: in the font «0» is almost twice as wide as «1», and the text would jump. */
fun TextStyle.tabularNumbers(): TextStyle = copy(fontFeatureSettings = "tnum")

/** Text styles of the theme in the composition, read through `AppTheme.typography`. */
val LocalTypography = staticCompositionLocalOf { AppTypography() }