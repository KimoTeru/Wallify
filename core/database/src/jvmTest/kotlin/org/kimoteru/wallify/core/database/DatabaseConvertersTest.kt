package org.kimoteru.wallify.core.database

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.kimoteru.wallify.core.database.converter.DatabaseConverters

class DatabaseConvertersTest {

    private val converters = DatabaseConverters()

    @Test
    fun listsComeBackAsTheyWereSaved() {
        listOf(emptyList(), listOf(1, 2)).forEach { numbers ->
            assertEquals(numbers, converters.toIntList(converters.fromIntList(numbers)))
        }
        val words = listOf("lake", "\"sea\"")
        assertEquals(words, converters.toStringList(converters.fromStringList(words)))
    }

    @Test
    fun nothingIsSavedAsNothing() {
        assertNull(converters.fromIntList(null))
        assertNull(converters.toIntList(null))
        assertNull(converters.fromStringList(null))
        assertNull(converters.toStringList(null))
    }
}