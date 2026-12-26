package org.kimoteru.wallify.core.database.dao

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.database.entity.ListEntryEntity
import org.kimoteru.wallify.core.database.entity.ListStateEntity
import org.kimoteru.wallify.core.database.inMemoryDatabase

class ListDaoTest {

    private val database = inMemoryDatabase()
    private val listDao = database.listDao()

    @AfterTest
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun newEntryReplacesTheOneAtItsPlace() = runTest {
        save("list", "a", "b", "c")

        listDao.insertEntries(listOf(ListEntryEntity(listKey = "list", position = 1, itemId = "x")))

        assertEquals(listOf("a", "x", "c"), listDao.getItemIds("list", 0, 10))
    }

    @Test
    fun rangeOfIdsLeavesItsEndOut() = runTest {
        save("list", "a", "b", "c", "d")

        assertEquals(listOf("b", "c"), listDao.getItemIds("list", 1, 3))
    }

    @Test
    fun droppedTailLeavesTheHeadAndTheOtherLists() = runTest {
        save("list", "a", "b", "c")
        save("other", "a", "b", "c")

        listDao.deleteEntriesFrom("list", fromPosition = 1)

        assertEquals(listOf("a"), listDao.getItemIds("list", 0, 10))
        assertEquals(3, listDao.countEntries("other"))
    }

    @Test
    fun endIsSetOnlyForAListWithAState() = runTest {
        listDao.upsertState(ListStateEntity(listKey = "list", updatedAtEpochMillis = 5))

        listDao.setEnded("list", isEnded = true)
        listDao.setEnded("unknown", isEnded = true)

        assertEquals(true, listDao.isEnded("list"))
        assertEquals(5, listDao.getUpdatedAt("list"))
        assertNull(listDao.isEnded("unknown"))
    }

    @Test
    fun prefixIsPlainTextAndNotAPattern() = runTest {
        listOf("a_b:1", "a_b:2", "axb:1", "other").forEach { key ->
            listDao.upsertState(ListStateEntity(listKey = key, updatedAtEpochMillis = 5))
        }

        listDao.deleteStatesByPrefix("a_b:")

        assertNull(listDao.getUpdatedAt("a_b:1"))
        assertNull(listDao.getUpdatedAt("a_b:2"))
        assertNotNull(listDao.getUpdatedAt("axb:1"))
        assertNotNull(listDao.getUpdatedAt("other"))
    }

    @Test
    fun onlyListsLoadedBeforeTheThresholdAreDropped() = runTest {
        save("old", "a")
        save("new", "a")
        listDao.upsertState(ListStateEntity(listKey = "old", updatedAtEpochMillis = 9))
        listDao.upsertState(ListStateEntity(listKey = "new", updatedAtEpochMillis = 10))

        listDao.deleteEntriesOfStatesBefore(10)
        listDao.deleteStatesBefore(10)

        assertEquals(0, listDao.countEntries("old"))
        assertNull(listDao.getUpdatedAt("old"))
        assertEquals(1, listDao.countEntries("new"))
        assertEquals(10, listDao.getUpdatedAt("new"))
    }

    private suspend fun save(listKey: String, vararg ids: String) {
        listDao.insertEntries(
            ids.mapIndexed { index, id -> ListEntryEntity(listKey = listKey, position = index, itemId = id) }
        )
    }
}