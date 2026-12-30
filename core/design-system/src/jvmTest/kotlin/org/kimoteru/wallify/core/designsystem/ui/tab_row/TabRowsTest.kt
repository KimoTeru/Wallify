package org.kimoteru.wallify.core.designsystem.ui.tab_row

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import org.kimoteru.wallify.core.designsystem.componentTest
import org.kimoteru.wallify.core.designsystem.press

class TabRowsTest {

    @Test
    fun markStandsBehindTheSelectedTab() {
        var selected by mutableIntStateOf(0)

        componentTest(
            content = {
                DefaultTabRow(
                    modifier = Modifier.testTag("tabs"),
                    tabs = listOf("A", "B"),
                    selectedTabIndex = selected,
                    onChangeTab = { selected = it }
                )
            }
        ) {
            val (marked, bare) = tabColors()

            press("B")

            assertNotEquals(marked, bare)
            assertEquals(bare to marked, tabColors())
        }
    }

    /** A point of each tab away from its text. */
    private fun ComposeUiTest.tabColors(): Pair<Color, Color> {
        val pixels = onNodeWithTag("tabs").captureToImage().toPixelMap()
        val y = pixels.height / 2

        return pixels[pixels.width / 8, y] to pixels[pixels.width * 5 / 8, y]
    }
}