package org.kimoteru.wallify.core.common.extensions

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.kimoteru.wallify.core.common.base.getNameHash

class ListsAndTextTest {

    private data class Item(val id: Long, val name: String)

    private enum class Mode { ONLY_WIFI }

    @Test
    fun changesOfAListAreFoundById() {
        val old = listOf(Item(1, "a"), Item(2, "b"), Item(3, "c"))
        val new = listOf(Item(2, "b"), Item(3, "changed"), Item(4, "d"))

        val changes = old.diffById(new) { it.id }

        assertEquals(DiffListResult(listOf(Item(4, "d")), listOf(Item(3, "changed")), listOf(Item(1, "a"))), changes)
    }

    @Test
    fun listsAreComparedByIdInAnyOrder() {
        val items = listOf(Item(1, "a"), Item(2, "b"))

        assertTrue(items.listsEqualById(listOf(Item(2, "x"), Item(1, "y"))) { it.id })
        assertFalse(items.listsEqualById(listOf(Item(1, "a"))) { it.id })
        assertFalse(items.listsEqualById(listOf(Item(1, "a"), Item(3, "b"))) { it.id })
        assertFalse(items.listsEqualById(null) { it.id })
        assertTrue((null as List<Item>?).listsEqualById(null) { it.id })
    }

    @Test
    fun namesOfOptionsAreReadable() {
        assertEquals("only_wifi", Mode.ONLY_WIFI.lowercaseName())
        assertEquals("only wifi", Mode.ONLY_WIFI.lowercaseNameWithSpaces())
    }

    @Test
    fun signsAreWhatTheyAreCalled() {
        val signs = String.run {
            listOf(Question, Dot, SemicolonSpace, Comma, CommaSpace, NewLine, X, Slash, Dash, Dollar, Percent) +
                listOf(Bullet, Star, OpenParenthesis, CloseParenthesis, Nbsp, Unknown, Hash, At)
        }

        assertEquals("?.; ,, \nx/-$%•*()\u00A0unknown#@", signs.joinToString(String.Empty))
    }

    @Test
    fun textIsPreparedForTheScreen() {
        assertEquals("Lake", "lake".titleCaseFirstChar())
        assertNull("lake".toNullIf { it.length > 3 })
        assertEquals("sea", "sea".toNullIf { it.length > 3 })
    }

    @Test
    fun nameWithoutAPhotoIsShownByItsInitials() {
        assertEquals("JE", "jane example of the family".initials())
        assertEquals("J", "Jane".initials())
        assertEquals("", "".initials())
        assertNull("  ".nullIfBlank())
    }

    @Test
    fun onlyAFullHexColorIsAColor() {
        assertEquals(0xFF26404D, "#26404D".toArgbOrNull())
        listOf("#264", "26404G", "").forEach { assertNull(it.toArgbOrNull(), it) }
    }

    @Test
    fun emailNeedsANameAndADomain() {
        assertTrue("jane@example.com".isValidEmail())
        listOf("", "jane", "jane@", "jane@example", "@example.com").forEach { assertFalse(it.isValidEmail(), it) }
    }

    @Test
    fun fileWithoutANameGetsTheDefaultOne() {
        assertEquals("file", "https://example.com/".fileNameFromUrl())
        assertEquals("100%", "https://example.com/100%.jpg".fileNameFromUrl())
        assertEquals("bin", "https://example.com/photo".formatFromUrl())
        assertEquals("lake", "photos/lake.jpg".fileNameFromUrl())
    }

    @Test
    fun hashDependsOnTheType() {
        assertEquals(getNameHash<Item>(), getNameHash<Item>())
        assertNotEquals(getNameHash<Item>(), getNameHash<Mode>())
    }
}