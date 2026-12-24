package org.kimoteru.wallify.core.data.cache

import androidx.room.Room
import androidx.room.useReaderConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.database.AppDatabase
import org.kimoteru.wallify.core.database.entity.ListEntryEntity
import org.kimoteru.wallify.core.database.entity.ListStateEntity
import org.kimoteru.wallify.core.database.entity.StatisticsEntity
import org.kimoteru.wallify.core.database.entity.toEntity
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoUrls
import org.kimoteru.wallify.core.model.stats.StatSeries
import org.kimoteru.wallify.core.model.topic.Topic
import org.kimoteru.wallify.core.model.user.User

class CacheDatabaseCleanerTest {

    private val database = Room.inMemoryDatabaseBuilder<AppDatabase>()
        .setDriver(BundledSQLiteDriver())
        .build()
    private val listDao = database.listDao()
    private val time = FakeTimeProvider(now = CacheTtl.Retention.inWholeMilliseconds * 2)
    private val cleaner = CacheDatabaseCleaner(
        listDao = listDao,
        photoDao = database.photoDao(),
        userDao = database.userDao(),
        collectionDao = database.collectionDao(),
        topicDao = database.topicDao(),
        statsDao = database.statsDao(),
        time = time
    )

    @AfterTest
    fun closeDatabase() {
        database.close()
    }

    /** The tables are read from the database itself, so a new one that [CacheDatabaseCleaner] forgets fails here. */
    @Test
    fun nothingOfTheUserIsLeftAfterClearAll() = runTest {
        saveOneOfEach(listAge = time.now)
        assertTrue(rowCounts().values.all { it > 0 }, "Fill every table in this test: ${rowCounts()}")

        cleaner.clearAll()

        assertEquals(rowCounts().mapValues { 0 }, rowCounts())
    }

    @Test
    fun oldListsGoWithTheItemsNobodyElseHolds() = runTest {
        saveOneOfEach(listAge = 0)

        cleaner.pruneStale()

        val left = rowCounts().filterValues { it > 0 }
        assertEquals(setOf("user"), left.keys)
        assertNotNull(database.userDao().getCurrent())
    }

    @Test
    fun freshListsKeepTheirItems() = runTest {
        saveOneOfEach(listAge = time.now)
        val before = rowCounts()

        cleaner.pruneStale()

        assertEquals(before, rowCounts())
    }

    @Test
    fun photoOfAFreshListSurvivesTheOldOne() = runTest {
        database.photoDao().upsertAll(listOf(photo("a").toEntity(isDetailed = false)))
        saveList("old", age = 0, "a", "b")
        saveList("fresh", age = time.now, "a")
        database.photoDao().upsertAll(listOf(photo("b").toEntity(isDetailed = false)))

        cleaner.pruneStale()

        assertNotNull(database.photoDao().get("a"))
        assertNull(database.photoDao().get("b"))
    }

    private suspend fun saveOneOfEach(listAge: Long) {
        database.photoDao().upsertAll(listOf(photo("photo").toEntity(isDetailed = true)))
        database.userDao().upsertAll(listOf(user("me").toEntity(isDetailed = true, isCurrent = true)))
        database.collectionDao().upsert(collection(7).toEntity())
        database.topicDao().upsert(topic("topic").toEntity())
        database.statsDao().upsertStatistics(
            StatisticsEntity(
                key = "stats",
                downloads = StatSeries(total = 1, change = 1, values = emptyList()),
                views = StatSeries(total = 1, change = 1, values = emptyList())
            )
        )
        listDao.upsertState(ListStateEntity(listKey = "item:stats", updatedAtEpochMillis = listAge))
        saveList("photos", age = listAge, "photo")
        saveList("collections", age = listAge, "7")
        saveList("topics", age = listAge, "topic")
    }

    private suspend fun saveList(listKey: String, age: Long, vararg ids: String) {
        listDao.putEntries(listKey = listKey, itemIds = ids.toList(), startPosition = 0, isRefresh = true)
        listDao.upsertState(ListStateEntity(listKey = listKey, updatedAtEpochMillis = age))
    }

    private suspend fun rowCounts(): Map<String, Int> = database.useReaderConnection { connection ->
        val tables = connection.usePrepared(
            "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite%' " +
                "AND name NOT LIKE 'room%' AND name != 'android_metadata'"
        ) { statement ->
            buildList { while (statement.step()) add(statement.getText(0)) }
        }

        tables.associateWith { table ->
            connection.usePrepared("SELECT COUNT(*) FROM `$table`") { statement ->
                statement.step()
                statement.getLong(0).toInt()
            }
        }
    }

    private fun photo(id: String): Photo = Photo(
        id = id,
        width = 1,
        height = 1,
        color = "#000000",
        blurHash = null,
        description = null,
        urls = PhotoUrls(raw = "raw", full = "full", regular = "regular", small = "small", thumb = "thumb"),
        htmlUrl = null,
        downloadLocation = null,
        location = null,
        tags = emptyList(),
        downloads = null,
        exif = null,
        currentUserCollectionIds = emptyList(),
        user = null
    )

    private fun user(id: String): User = User(
        id = id,
        username = id,
        name = "Jane Example",
        firstName = null,
        lastName = null,
        bio = null,
        location = null,
        portfolioUrl = null,
        instagramUsername = null,
        email = null,
        totalPhotos = 0,
        totalCollections = 0,
        profileImage = null,
        profileUrl = null
    )

    private fun collection(id: Int): PhotoCollection = PhotoCollection(
        id = id,
        title = "Collection",
        description = null,
        totalPhotos = 0,
        isPrivate = false,
        coverPhoto = null,
        user = null
    )

    private fun topic(id: String): Topic = Topic(
        id = id,
        slug = id,
        title = "Topic",
        description = null,
        totalPhotos = 0,
        coverPhoto = null,
        isIllustration = false
    )
}