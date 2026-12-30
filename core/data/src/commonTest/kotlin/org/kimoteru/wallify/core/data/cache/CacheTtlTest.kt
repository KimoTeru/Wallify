package org.kimoteru.wallify.core.data.cache

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.data.prefs.FakeDataStorePrefs
import org.kimoteru.wallify.core.testing.fake.FakeTimeProvider
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days

class CacheTtlTest {

    private val time = FakeTimeProvider(now = 1_000_000L)
    private val listDao = FakeListDao()
    private val cacheLoader = CacheLoader(
        listDao = listDao,
        budget = RequestBudget(preferences = FakeDataStorePrefs(), time = time),
        time = time,
        transaction = { it() }
    )
    private val database = MutableStateFlow<String?>(null)
    private val databaseList = MutableStateFlow<List<String>>(emptyList())
    private var requests = 0

    private fun item(ttl: Duration) = testBackendCache(cacheLoader).refreshableFlow(
        entry = CacheEntry("item:photo", ttl),
        source = ItemSource(
            roomFlow = { database },
            remoteCall = {
                requests++
                Response.Success("remote")
            },
            save = { remote -> database.value = remote },
            toDomain = { it }
        )
    )

    private fun list(ttl: Duration) = testBackendCache(cacheLoader).refreshableListFlow(
        entry = CacheEntry("collections:user:test", ttl),
        source = ListSource(
            roomFlow = { databaseList },
            remoteCall = {
                requests++
                Response.Success(listOf("remote"))
            },
            save = { remote -> databaseList.value = remote },
            toDomain = { it }
        )
    )

    @Test
    fun `nothing is removed before it is old`() {
        val ages = listOf(CacheTtl.Feed, CacheTtl.Item, CacheTtl.Photo, CacheTtl.UserCollections, CacheTtl.Slow)

        ages.forEach { ttl -> assertTrue(ttl < CacheTtl.Retention) }
    }

    @Test
    fun `photo is not requested again within two weeks but is after them`() = runTest {
        backgroundScope.launch { item(CacheTtl.Photo).toList(mutableListOf()) }
        runCurrent()

        time.now += 13.days.inWholeMilliseconds
        backgroundScope.launch { item(CacheTtl.Photo).toList(mutableListOf()) }
        runCurrent()
        assertEquals(1, requests)

        time.now += 1.days.inWholeMilliseconds + 1
        backgroundScope.launch { item(CacheTtl.Photo).toList(mutableListOf()) }
        runCurrent()
        assertEquals(2, requests)
    }

    @Test
    fun `collections of the user are not requested again within a day but are after it`() = runTest {
        assertEquals(1.days, CacheTtl.UserCollections)
        backgroundScope.launch { list(CacheTtl.UserCollections).toList(mutableListOf()) }
        runCurrent()

        time.now += 23 * 60 * 60 * 1000L
        backgroundScope.launch { list(CacheTtl.UserCollections).toList(mutableListOf()) }
        runCurrent()
        assertEquals(1, requests)

        time.now += 2 * 60 * 60 * 1000L
        backgroundScope.launch { list(CacheTtl.UserCollections).toList(mutableListOf()) }
        runCurrent()
        assertEquals(2, requests)
    }
}