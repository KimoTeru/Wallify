package org.kimoteru.wallify.core.designsystem.ui.adaptive

import androidx.window.core.layout.WindowSizeClass
import androidx.window.core.layout.computeWindowSizeClass
import kotlin.test.Test
import kotlin.test.assertEquals

/** The choice of the layout at both sides of every width boundary. */
class WindowTypeTest {

    /** The size class of a window of this width, found the way the adaptive library finds it. */
    private fun windowOfWidth(widthDp: Int): WindowSizeClass =
        WindowSizeClass.BREAKPOINTS_V2.computeWindowSizeClass(widthDp, 900)

    @Test
    fun layoutChangesAt600And840() {
        val widths = listOf(599, 600, 839, 840)

        val types = widths.map { width -> windowOfWidth(width).toWindowType() }

        val expected = listOf(WindowType.Compact, WindowType.Medium, WindowType.Medium, WindowType.Expanded)
        assertEquals(expected, types)
    }

    @Test
    fun roomForTwoColumnsOfTextStartsAt1200() {
        val widths = listOf(1199, 1200)

        val answers = widths.map { width -> windowOfWidth(width).hasRoomForTwoColumns }

        assertEquals(listOf(false, true), answers)
    }
}