package org.kimoteru.wallify.core.data.cache

import androidx.paging.ExperimentalPagingApi
import androidx.paging.LoadType
import androidx.paging.PagingConfig
import androidx.paging.PagingState
import androidx.paging.RemoteMediator
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.data.repository.CacheTestEnvironment
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.testing.data.photo

/** One page of a list is saved whole or not at all, on the real database. */
@OptIn(ExperimentalPagingApi::class)
class ListPageTransactionTest {

    private val environment = CacheTestEnvironment()

    @AfterTest
    fun closeDatabase() = environment.database.close()

    @Test
    fun `a page that fails between its writes leaves nothing saved`() = runTest {
        // The id is asked for after the photos are written and before their places are.
        val mediator = mediator(itemId = { error("no place for the photo") })

        val result = mediator.load(LoadType.REFRESH, emptyState())

        assertIs<RemoteMediator.MediatorResult.Error>(result)
        assertEquals(emptyList(), environment.database.photoDao().getByIds(listOf("photo")))
    }

    private fun mediator(itemId: (Photo) -> String) = ListRemoteMediator<Int, Photo>(
        listKey = "test:list",
        ttl = 5.minutes,
        loader = environment.loader,
        dispatchers = FakeAppDispatchers(),
        listDao = environment.database.listDao(),
        fetch = { _, _ -> Response.Success(listOf(photo())) },
        itemId = itemId,
        saveItems = environment.store::savePhotoSummaries
    )

    private fun emptyState() = PagingState<Int, Int>(
        pages = emptyList(),
        anchorPosition = null,
        config = PagingConfig(pageSize = 2),
        leadingPlaceholderCount = 0
    )
}