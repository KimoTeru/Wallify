package org.kimoteru.wallify.core.common.paging

import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingDataEvent
import androidx.paging.PagingDataPresenter
import androidx.paging.PagingSource
import androidx.paging.PagingState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.response.Response

@OptIn(ExperimentalCoroutinesApi::class)
class PagersTest {

    @Test
    fun listIsReadFromTheFirstPageByPagesOfOneSize() = runTest {
        val requests = mutableListOf<Pair<Int, Int>>()
        val pages = createPager(pageSize = 2, prefetchDistance = 1) { page, size ->
            requests += page to size
            Response.Success(if (page == 1) listOf("a", "b") else listOf("c"))
        }

        val shown = shown(pages.first())

        assertEquals(listOf("a", "b"), shown.take(2))
        assertEquals(1 to 2, requests.first())
        assertEquals(setOf(2), requests.map { it.second }.toSet())
    }

    @Test
    fun pageHasThirtyItemsByDefault() = runTest {
        var requested = 0
        val pages = createPager { _, size ->
            requested = size
            Response.Success(listOf("a"))
        }

        assertEquals(listOf("a"), shown(pages.first()))
        assertEquals(30, requested)
    }

    @Test
    fun repeatedItemsAreDropped() = runTest {
        val data = PagingData.from(listOf("lake", "sea", "lamp")).distinctPagingBy { it.first() }

        assertEquals(listOf("lake", "sea"), shown(data))
    }

    /** The list goes on from the page the user looks at, not from the first one. */
    @Test
    fun refreshReturnsToThePageOnTheScreen() {
        val source = ResponsePagingSource<String> { _, _ -> Response.Success(emptyList()) }
        val middle = PagingSource.LoadResult.Page(listOf("c", "d"), prevKey = 1, nextKey = 3)
        val first = PagingSource.LoadResult.Page(listOf("a", "b"), prevKey = null, nextKey = 2)

        assertEquals(2, source.getRefreshKey(state(anchor = 0, middle)))
        assertEquals(1, source.getRefreshKey(state(anchor = 0, first)))
        assertNull(source.getRefreshKey(state(anchor = null, first)))
    }

    private fun state(anchor: Int?, page: PagingSource.LoadResult.Page<Int, String>) = PagingState(
        pages = listOf(page),
        anchorPosition = anchor,
        config = PagingConfig(pageSize = 2),
        leadingPlaceholderCount = 0
    )

    private fun TestScope.shown(data: PagingData<String>): List<String> {
        val presenter = object : PagingDataPresenter<String>(mainContext = UnconfinedTestDispatcher(testScheduler)) {
            override suspend fun presentPagingDataEvent(event: PagingDataEvent<String>) = Unit
        }
        backgroundScope.launch { presenter.collectFrom(data) }
        runCurrent()

        return presenter.snapshot().items
    }
}