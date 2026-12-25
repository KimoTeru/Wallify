package org.kimoteru.wallify.core.designsystem.theme

import kotlin.test.Test
import kotlin.test.assertEquals
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppCorners
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppPaddings
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppSizes

class AppCornersTest {

    private val corner = AppCorners()
    private val padding = AppPaddings()
    private val size = AppSizes()

    @Test
    fun cardFitsIntoTheCornerOfAPanel() {
        assertEquals(corner.panel - padding.mediumSpecial, corner.medium)
    }

    @Test
    fun menuOpensWithTheCornerOfItsButton() {
        assertEquals(size.navigation.railWidth / 2, corner.panel)
    }

    @Test
    fun controlOfOneLineIsACapsule() {
        assertEquals(size.control.height / 2, corner.large)
    }
}