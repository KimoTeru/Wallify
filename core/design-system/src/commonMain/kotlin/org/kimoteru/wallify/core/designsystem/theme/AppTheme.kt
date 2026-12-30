package org.kimoteru.wallify.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppAlphas
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppBlurs
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppBorderWidths
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppColors
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppCorners
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppDurationAnim
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppElevations
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppGradient
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppMotion
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppPaddings
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppRatios
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppScales
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppSizes
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppTypography
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppZIndex
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalAlphas
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalBlurs
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalBorderWidths
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalColors
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalCorners
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalDurationAnim
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalElevations
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalGradients
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalMotion
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalPaddings
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalRatios
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalScales
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalSizes
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalTypography
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalZIndex

/** The tokens of the current theme: everything a screen takes its colors, texts and sizes from. */
object AppTheme {
    /** What everything is painted with; differs between the day and the night theme. */
    val color: AppColors
        @Composable
        @ReadOnlyComposable
        get() = LocalColors.current

    /** The multicolor fills that a single color cannot give. */
    val gradient: AppGradient
        @Composable
        @ReadOnlyComposable
        get() = LocalGradients.current

    /** The text styles, from headings to captions. */
    val typography: AppTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalTypography.current

    /** Radii of rounded shapes. */
    val corner: AppCorners
        @Composable
        @ReadOnlyComposable
        get() = LocalCorners.current

    /** Gaps inside and between elements. */
    val padding: AppPaddings
        @Composable
        @ReadOnlyComposable
        get() = LocalPaddings.current

    /** Heights of shadows. */
    val elevation: AppElevations
        @Composable
        @ReadOnlyComposable
        get() = LocalElevations.current

    /** Levels of transparency. */
    val alpha: AppAlphas
        @Composable
        @ReadOnlyComposable
        get() = LocalAlphas.current

    /** Factors an element is enlarged or shrunk by, such as while it is pressed or zoomed. */
    val scale: AppScales
        @Composable
        @ReadOnlyComposable
        get() = LocalScales.current

    /** Thickness of outlines. */
    val borderWidth: AppBorderWidths
        @Composable
        @ReadOnlyComposable
        get() = LocalBorderWidths.current

    /** Lengths of animations, already with the speed the user has chosen. */
    val durationAnim: AppDurationAnim
        @Composable
        @ReadOnlyComposable
        get() = LocalDurationAnim.current

    /** Which kinds of motion the user has left on. */
    val motion: AppMotion
        @Composable
        @ReadOnlyComposable
        get() = LocalMotion.current

    /** Sizes of icons and components. */
    val size: AppSizes
        @Composable
        @ReadOnlyComposable
        get() = LocalSizes.current

    /** Radii of the blur behind glass and overlays. */
    val blur: AppBlurs
        @Composable
        @ReadOnlyComposable
        get() = LocalBlurs.current

    /** Proportions of width to height, such as of photo cards. */
    val ratio: AppRatios
        @Composable
        @ReadOnlyComposable
        get() = LocalRatios.current

    /** Which of the overlapping layers of a screen is on top. */
    val zIndex: AppZIndex
        @Composable
        @ReadOnlyComposable
        get() = LocalZIndex.current
}