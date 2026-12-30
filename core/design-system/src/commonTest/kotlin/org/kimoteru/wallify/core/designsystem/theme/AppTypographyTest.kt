package org.kimoteru.wallify.core.designsystem.theme

import androidx.compose.ui.text.style.LineHeightStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppTypography

class AppTypographyTest {

    private val typography = AppTypography()

    @Test
    fun everyStyleKeepsTheFullLineBoxOfTheMockup() {
        val expected = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.None
        )
        val styles = with(typography) { listOf(h1, h2, h3, h4, h5, h6, h7, h8, caps) }

        styles.forEach { assertEquals(expected, it.regular.lineHeightStyle) }
    }
}