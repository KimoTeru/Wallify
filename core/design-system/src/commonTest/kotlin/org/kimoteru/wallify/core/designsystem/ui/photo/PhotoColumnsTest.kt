package org.kimoteru.wallify.core.designsystem.ui.photo

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import org.kimoteru.wallify.core.designsystem.theme.compositions.PhotoGridSize

class PhotoColumnsTest {

    private val photoGrid = PhotoGridSize(expandedColumns = 4, minCardWidth = 190.dp)

    @Test
    fun narrowContentKeepsTheSmallestNumberOfColumns() {
        assertEquals(4, photoGrid.columnsFor(width = 600.dp, gap = 16.dp))
    }

    @Test
    fun columnIsAddedOnceAWholeCardFits() {
        // Five cards and four gaps.
        assertEquals(4, photoGrid.columnsFor(width = 1013.dp, gap = 16.dp))
        assertEquals(5, photoGrid.columnsFor(width = 1014.dp, gap = 16.dp))
    }

    @Test
    fun wideContentHasNoLargestNumberOfColumns() {
        assertEquals(12, photoGrid.columnsFor(width = 2500.dp, gap = 16.dp))
    }
}