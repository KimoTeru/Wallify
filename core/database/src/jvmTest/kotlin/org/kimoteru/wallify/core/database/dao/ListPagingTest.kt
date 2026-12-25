package org.kimoteru.wallify.core.database.dao

import androidx.paging.PagingSource
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.database.entity.ListEntryEntity
import org.kimoteru.wallify.core.database.entity.PhotoEntity
import org.kimoteru.wallify.core.database.inMemoryDatabase

class ListPagingTest {

    private val database = inMemoryDatabase()
    private val listDao = database.listDao()
    private val photoDao = database.photoDao()

    @AfterTest
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun photosComeInTheOrderOfTheList() = runTest {
        saveList("c", "a", "b")

        val page = loadPage()

        assertEquals(listOf("c", "a", "b"), page.data.map { it.id })
    }

    @Test
    fun photoOfTwoPagesIsShownOnceAtItsFirstPlace() = runTest {
        saveList("a", "b", "b", "c", "a")

        val page = loadPage()

        assertEquals(listOf("a", "b", "c"), page.data.map { it.id })
        assertEquals(0, page.itemsAfter)
    }

    @Test
    fun offsetOfALaterPageDoesNotCountTheRepeats() = runTest {
        saveList("a", "b", "b", "c", "d")

        val page = loadPage(offset = 2, size = 1)

        assertEquals(listOf("c"), page.data.map { it.id })
        assertEquals(2, page.itemsBefore)
        assertEquals(1, page.itemsAfter)
    }

    @Test
    fun repeatsCountAsRowsButNotAsItems() = runTest {
        saveList("a", "b", "b", "c", "a")

        assertEquals(5, listDao.countEntries(LIST_KEY))
        assertEquals(3, listDao.countItems(LIST_KEY))
    }

    @Test
    fun photoOfAnotherListIsNotShown() = runTest {
        saveList("a", "b")
        photoDao.upsertAll(listOf(photo("z")))
        listDao.insertEntries(listOf(ListEntryEntity(listKey = "other", position = 0, itemId = "z")))

        assertEquals(listOf("a", "b"), loadPage().data.map { it.id })
    }

    private suspend fun saveList(vararg ids: String) {
        photoDao.upsertAll(ids.distinct().map(::photo))
        listDao.insertEntries(
            ids.mapIndexed { index, id -> ListEntryEntity(listKey = LIST_KEY, position = index, itemId = id) }
        )
    }

    private suspend fun loadPage(
        offset: Int? = null,
        size: Int = 10
    ): PagingSource.LoadResult.Page<Int, PhotoEntity> {
        val params = PagingSource.LoadParams.Refresh(key = offset, loadSize = size, placeholdersEnabled = true)

        return assertIs(photoDao.pagingSource(LIST_KEY).load(params))
    }

    private fun photo(id: String) = PhotoEntity(
        id = id,
        width = 1,
        height = 1,
        color = "#000000",
        blurHash = null,
        description = null,
        altDescription = null,
        createdAt = null,
        updatedAt = null,
        promotedAt = null,
        isPublicDomain = null,
        urlRaw = id,
        urlFull = id,
        urlLarge = id,
        urlRegular = id,
        urlSmall = id,
        urlThumb = id,
        htmlUrl = null,
        downloadLocation = null,
        location = null,
        coordinates = null,
        tags = emptyList(),
        downloads = null,
        exif = null,
        currentUserCollectionIds = emptyList(),
        user = null,
        isDetailed = false
    )

    private companion object {
        const val LIST_KEY = "photos:test"
    }
}