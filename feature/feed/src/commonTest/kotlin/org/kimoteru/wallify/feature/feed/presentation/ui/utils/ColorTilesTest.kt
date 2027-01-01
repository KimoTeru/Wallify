package org.kimoteru.wallify.feature.feed.presentation.ui.utils

import kotlin.test.Test
import kotlin.test.assertEquals

class ColorTilesTest {

    @Test
    fun rowsAreFewAndAboutTheSame() {
        mapOf(
            20 to listOf(11),
            11 to listOf(11),
            10 to listOf(6, 5),
            6 to listOf(6, 5),
            5 to listOf(4, 4, 3)
        ).forEach { (maxInRow, sizes) ->
            val rows = List(11) { index -> index }.chunked(evenRowSize(count = 11, maxInRow = maxInRow))

            assertEquals(sizes, rows.map { row -> row.size }, "$maxInRow in a row")
        }
    }

    @Test
    fun rowWithoutColorsCanBeAskedFor() = assertEquals(1, evenRowSize(count = 0, maxInRow = 6))
}