package org.kimoteru.wallify.core.designsystem.theme.compositions

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** The colors of one theme, grouped by what they paint. */
data class AppColors(
    val basic: BasicColors,
    val icons: IconColors,
    val text: TextColors,
    val glass: GlassColors,
    val photo: PhotoColors = PhotoColors()
) {
    companion object {
        /** The day theme. */
        val LightColors = AppColors(
            basic = BasicColors(
                background = Color(0xFFF1F2F5),
                primary = Color(0xFF2454E6),
                white = Color(0xFFFFFFFF),
                black = Color(0xFF000000),
                dark = Color(0xFF0B0E17),
                transparent = Color(0x00000000),
                card = CardColors(
                    basic = Color(0xFFFFFFFF),
                    onSurface = Color(0xFFFFFFFF),
                    reversed = Color(0xFF22252C)
                ),
                error = Color(0xFFBA1A1A),
                button = ButtonColors(
                    primary = Color(0xFF2454E6),
                    secondary = Color(0xFFE6E8EE),
                    segment = Color(0xFFFFFFFF)
                )
            ),
            icons = IconColors(
                care = Color(0xFF5A5E69),
                nav = Color(0xFFC6C9D1)
            ),
            text = TextColors(
                title = Color(0xFF16181D),
                subtitle = Color(0xFF5A5E69),
                common = Color(0xFF2A2D34),
                fieldType = Color(0xFF16181D),
                fieldHint = Color(0xFF636772),
                reversed = Color(0xFFFFFFFF),
                onReversed = Color(0xFFFFFFFF),
                onSegment = Color(0xFF16181D)
            ),
            // The day is not the night turned over: white cards stand on a neutral gray by their tone, so the
            // hairline is barely there, and what lies in or on a card is a step of the ink color.
            glass = GlassColors(
                sub = Color(0x1016181D),
                standard = Color(0xFFFFFFFF),
                elevated = Color(0x1416181D),
                hover = Color(0x1F16181D),
                edge = Color(0x1416181D),
                edgeTop = Color(0x0A16181D),
                floating = Color(0xEBFFFFFF),
                dock = Color(0x8CFFFFFF),
                liquid = Color(0x08FFFFFF),
                panel = Color(0xD1FFFFFF),
                solid = Color(0xFFFFFFFF),
                scrim = Color(0x6616181D),
                divider = Color(0x1416181D)
            )
        )

        // For AMOLED screens: the background is pure black, so its pixels are off and the photos have no frame around
        // them. The surfaces are neutral grays without a tint of their own, just light enough to stand on the black.
        val DarkColors = AppColors(
            basic = BasicColors(
                background = Color(0xFF000000),
                primary = Color(0xFFFFFFFF),
                white = Color(0xFFFFFFFF),
                black = Color(0xFF000000),
                dark = Color(0xFF000000),
                transparent = Color(0x00000000),
                card = CardColors(
                    basic = Color(0xFF121214),
                    onSurface = Color(0xFF18181B),
                    reversed = Color(0xFFFFFFFF)
                ),
                error = Color(0xFFFFB4AB),
                button = ButtonColors(
                    primary = Color(0xFFFFFFFF),
                    secondary = Color(0xFF232326),
                    segment = Color(0xFFFFFFFF)
                )
            ),
            icons = IconColors(
                care = Color(0xFFA3A3AB),
                nav = Color(0xFF45454B)
            ),
            text = TextColors(
                title = Color(0xFFFFFFFF),
                subtitle = Color(0xFFA3A3AB),
                common = Color(0xFFE6E6EA),
                fieldType = Color(0xFFFFFFFF),
                fieldHint = Color(0xFF85858D),
                reversed = Color(0xFF000000),
                onReversed = Color(0xFF000000),
                onSegment = Color(0xFF000000)
            ),
            glass = GlassColors(
                sub = Color(0x0FFFFFFF),
                standard = Color(0x17FFFFFF),
                elevated = Color(0x26FFFFFF),
                hover = Color(0x33FFFFFF),
                edge = Color(0x14FFFFFF),
                edgeTop = Color(0x33FFFFFF),
                floating = Color(0xB3141416),
                dock = Color(0x99141416),
                liquid = Color(0x08141416),
                panel = Color(0xC7141416),
                solid = Color(0xFF141416),
                scrim = Color(0x99000000),
                divider = Color(0x14FFFFFF)
            )
        )
    }
}

/**
 * The background, the accent, the surfaces and the pure colors. [dark] is what photos and loaders are darkened with;
 * unlike [black] it follows the tone of the theme.
 */
data class BasicColors(
    val background: Color,
    val primary: Color,
    val white: Color,
    val black: Color,
    val dark: Color,
    val transparent: Color,
    val card: CardColors,
    val error: Color,
    val button: ButtonColors
)

/** The opaque surfaces: a card, a card on a surface and one of the opposite tone. */
data class CardColors(
    val basic: Color,
    val onSurface: Color,
    val reversed: Color
)

/** [segment] is the sliding fill of a segmented control: a quiet one, a screen of settings has many of them. */
data class ButtonColors(
    val primary: Color,
    val secondary: Color,
    val segment: Color
)

/**
 * The colors of text by its role and by what it lies on: [common] is body text, [fieldType] is what the user types,
 * [reversed] lies on a fill of the opposite tone such as the primary button, [onReversed] on a reversed card,
 * [onSegment] on the selected part of a segmented control.
 */
data class TextColors(
    val title: Color,
    val subtitle: Color,
    val common: Color,
    val fieldType: Color,
    val fieldHint: Color,
    val reversed: Color,
    val onReversed: Color,
    val onSegment: Color
)

/**
 * The colors of icons that are not painted as text: [care] is a secondary mark that is still to be noticed (the handle
 * of a sheet, a pulsing placeholder), [nav] a faint one (dividers, an unchecked checkbox).
 */
data class IconColors(
    val care: Color,
    val nav: Color
)

/**
 * Translucent layers of the crystalline surfaces. [sub], [standard], [elevated] and [hover] are the fills of the
 * glass levels, [edge] and [edgeTop] draw the hairline border, [floating] fills panels and buttons over a sharp photo
 * (the day one is denser: a dark photo turns thin white glass gray), [dock] tints the frosted (blurred) bars that are
 * drawn over content, [liquid] is the thinner tone of the same panels made of liquid glass, [panel] is the dense tone
 * of the panels with much text,
 * [solid] fills sheets and dialogs that must not show what is behind them,
 * [scrim] dims the blurred screen under them (dark on both schemes, so a light dialog stands out on the day one too),
 * [divider] separates rows inside a glass container.
 */
data class GlassColors(
    val sub: Color,
    val standard: Color,
    val elevated: Color,
    val hover: Color,
    val edge: Color,
    val edgeTop: Color,
    val floating: Color,
    val dock: Color,
    val liquid: Color,
    val panel: Color,
    val solid: Color,
    val scrim: Color,
    val divider: Color
)

/**
 * Samples of the dominant colors the search filters photos by, the same on both schemes: they show a color, they do
 * not paint the interface. Used only by `ColorSwatch`.
 */
data class PhotoColors(
    val black: Color = Color(0xFF15171D),
    val white: Color = Color(0xFFF5F5F2),
    val yellow: Color = Color(0xFFF7CF3D),
    val orange: Color = Color(0xFFF58A33),
    val red: Color = Color(0xFFE5433D),
    val purple: Color = Color(0xFF8152E0),
    val magenta: Color = Color(0xFFD94A9D),
    val green: Color = Color(0xFF3FA75B),
    val teal: Color = Color(0xFF24B0AC),
    val blue: Color = Color(0xFF3569E6)
)

/** Colors of the current theme in the composition, read through `AppTheme.color`. */
val LocalColors = staticCompositionLocalOf { AppColors.DarkColors }