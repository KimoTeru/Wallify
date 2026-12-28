package org.kimoteru.wallify.core.designsystem.ui.paging

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class IndexedMemoryTest {

    private val memory = IndexedMemory<String>(id = { it })

    private fun shown(count: Int): List<String?> = List(count) { index -> memory[index] }

    @Test
    fun itemsOutsideTheReadPartStay() {
        memory.update(offset = 0, items = listOf("a", "b", "c"), size = 5)

        memory.update(offset = 2, items = listOf("c", "d"), size = 5)

        assertEquals(listOf("a", "b", "c", "d", null), shown(5))
    }

    @Test
    fun newItemAtTheTopForgetsTheOldPlaces() {
        memory.update(offset = 0, items = listOf("a", "b", "c"), size = 3)

        memory.update(offset = 0, items = listOf("new", "a"), size = 4)

        // "a" and "b" stood one place higher: kept there, "a" would be in the list twice.
        assertEquals(listOf("new", "a", null, null), shown(4))
    }

    @Test
    fun itemThatMovedIsNotRememberedAtItsOldPlace() {
        memory.update(offset = 0, items = listOf("a", "b"), size = 6)

        memory.update(offset = 3, items = listOf("c", "a"), size = 6)

        assertEquals(listOf(null, "b", null, "c", "a", null), shown(6))
    }

    @Test
    fun shorterListForgetsTheLongerOne() {
        memory.update(offset = 0, items = listOf("a", "b", "c"), size = 3)

        memory.update(offset = 0, items = listOf("a"), size = 1)

        assertNull(memory[1])
    }

    @Test
    fun emptyListForgetsEverything() {
        memory.update(offset = 0, items = listOf("a"), size = 1)

        memory.update(offset = 0, items = emptyList(), size = 0)

        assertNull(memory[0])
    }
}