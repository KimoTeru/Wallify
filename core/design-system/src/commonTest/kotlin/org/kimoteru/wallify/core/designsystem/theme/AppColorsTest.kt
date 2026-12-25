package org.kimoteru.wallify.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import kotlin.math.max
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertTrue
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppColors

/** The contrast WCAG 2.2 asks of small text (level AA). */
private const val MIN_CONTRAST = 4.5f

class AppColorsTest {

    private val schemes = mapOf("day" to AppColors.LightColors, "night" to AppColors.DarkColors)

    @Test
    fun textIsReadableOnEverySurfaceOfTheScreen() = forEachScheme { name, colors ->
        val background = colors.basic.background
        val card = colors.glass.standard.compositeOver(background)
        val surfaces = mapOf(
            "background" to background,
            "card" to card,
            "recessed pane in a card" to colors.glass.sub.compositeOver(card),
            "sheet" to colors.glass.solid
        )

        // A raised control has only its label.
        val raised = colors.glass.elevated.compositeOver(card)
        assertReadable("$name: title on a raised control", colors.text.title, raised)
        assertReadable("$name: text on a raised control", colors.text.common, raised)

        surfaces.forEach { (surface, color) ->
            assertReadable("$name: title on $surface", colors.text.title, color)
            assertReadable("$name: text on $surface", colors.text.common, color)
            assertReadable("$name: subtitle on $surface", colors.text.subtitle, color)
        }
    }

    @Test
    fun textIsReadableOnFilledControls() = forEachScheme { name, colors ->
        assertReadable("$name: main button", colors.text.reversed, colors.basic.button.primary)
        assertReadable("$name: chosen segment", colors.text.onSegment, colors.basic.button.segment)
        assertReadable("$name: dangerous button", colors.text.reversed, colors.basic.error)
    }

    /** The day panel is the hard one over a black photo, the night one over a white photo. */
    @Test
    fun titleIsReadableOnAPanelOverAnyPhoto() = forEachScheme { name, colors ->
        listOf(Color.Black, Color.White).forEach { photo ->
            assertReadable(
                "$name: title on a panel over $photo",
                colors.text.title,
                colors.glass.floating.compositeOver(photo)
            )
        }
    }

    private fun forEachScheme(check: (name: String, colors: AppColors) -> Unit) =
        schemes.forEach { (name, colors) -> check(name, colors) }

    private fun assertReadable(what: String, text: Color, surface: Color) {
        val lighter = max(text.luminance(), surface.luminance())
        val darker = min(text.luminance(), surface.luminance())
        val contrast = (lighter + 0.05f) / (darker + 0.05f)

        assertTrue(contrast >= MIN_CONTRAST, "$what: contrast is $contrast")
    }
}