package org.kimoteru.wallify.core.data.cache

import androidx.paging.ExperimentalPagingApi
import androidx.paging.LoadType
import androidx.paging.PagingConfig
import androidx.paging.PagingSource
import androidx.paging.PagingState
import androidx.paging.RemoteMediator
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.common.response.ResponseException
import org.kimoteru.wallify.core.data.prefs.FakeDataStorePrefs
import org.kimoteru.wallify.core.testing.fake.FakeTimeProvider
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalPagingApi::class)
class ListRemoteMediatorTest {

    private val listDao = FakeListDao()
    private val time = FakeTimeProvider(now = 1_000L)
    private val budget = RequestBudget(preferences = FakeDataStorePrefs(), time = time)
    private val loader = CacheLoader(listDao = listDao, budget = budget, time = time, transaction = { it() })
    private val savedItems = mutableListOf<String>()
    private val requestedPages = mutableListOf<Int>()
    private var backend: List<String> = emptyList()
    private var failure: ResponseError? = null

    private val mediator = ListRemoteMediator<String, String>(
        entry = CacheEntry(LIST_KEY, 5.minutes),
        loader = loader,
        dispatchers = FakeAppDispatchers(),
        source = PageSource(
            fetch = { page, size ->
                requestedPages.add(page)
                failure?.let { Response.Error(it) }
                    ?: Response.Success(backend.drop((page - 1) * size).take(size))
            },
            itemId = { it },
            save = { items -> savedItems.addAll(items) }
        )
    )

    private val state = PagingState<Int, String>(
        pages = emptyList(),
        anchorPosition = null,
        config = PagingConfig(pageSize = PAGE_SIZE),
        leadingPlaceholderCount = 0
    )

    @Test
    fun `list that was never loaded is refreshed on open`() = runTest {
        assertEquals(RemoteMediator.InitializeAction.LAUNCH_INITIAL_REFRESH, mediator.initialize())
    }

    @Test
    fun `fresh list is shown as it is`() = runTest {
        listDao.states[LIST_KEY] = 900L

        assertEquals(RemoteMediator.InitializeAction.SKIP_INITIAL_REFRESH, mediator.initialize())
    }

    @Test
    fun `old list is refreshed on open`() = runTest {
        listDao.states[LIST_KEY] = 1_000L - 6.minutes.inWholeMilliseconds

        assertEquals(RemoteMediator.InitializeAction.LAUNCH_INITIAL_REFRESH, mediator.initialize())
    }

    @Test
    fun `old list stays as it is once the background has spent its hour`() = runTest {
        backend = listOf("a", "b", "c")
        mediator.load(LoadType.REFRESH, state)
        time.now += 6.minutes.inWholeMilliseconds
        repeat(5) { budget.tryTake() }

        assertEquals(RemoteMediator.InitializeAction.SKIP_INITIAL_REFRESH, mediator.initialize())
    }

    @Test
    fun `list invalidated by the user is loaded without a place in the hour`() = runTest {
        backend = listOf("a", "b", "c")
        mediator.load(LoadType.REFRESH, state)
        repeat(5) { budget.tryTake() }

        listDao.deleteStatesByPrefix(LIST_KEY)

        assertEquals(RemoteMediator.InitializeAction.LAUNCH_INITIAL_REFRESH, mediator.initialize())
    }

    @Test
    fun `refresh saves the first page and the age of the list`() = runTest {
        backend = listOf("a", "b", "c", "d", "e")

        val result = mediator.load(LoadType.REFRESH, state)

        assertLoaded(result, isEnded = false)
        assertEquals(listOf("a", "b"), listDao.itemIds(LIST_KEY))
        assertEquals(listOf("a", "b"), savedItems)
        assertEquals(1_000L, listDao.states[LIST_KEY])
    }

    @Test
    fun `refresh that brings nothing new keeps the pages already loaded`() = runTest {
        backend = listOf("a", "b", "c")
        mediator.load(LoadType.REFRESH, state)
        append()

        mediator.load(LoadType.REFRESH, state)

        assertEquals(listOf("a", "b", "c"), listDao.itemIds(LIST_KEY))
        append()
        assertEquals(listOf(1, 2, 1), requestedPages)
    }

    @Test
    fun `list that got shorter loses its old tail`() = runTest {
        backend = listOf("a", "b", "c", "d")
        mediator.load(LoadType.REFRESH, state)
        append()

        backend = listOf("a")
        mediator.load(LoadType.REFRESH, state)

        assertEquals(listOf("a"), listDao.itemIds(LIST_KEY))
    }

    @Test
    fun `refresh with a new head drops the old tail`() = runTest {
        backend = listOf("a", "b", "c", "d")
        mediator.load(LoadType.REFRESH, state)
        append()

        backend = listOf("new", "a", "b", "c")
        mediator.load(LoadType.REFRESH, state)

        assertEquals(listOf("new", "a"), listDao.itemIds(LIST_KEY))
    }

    @Test
    fun `refresh of an invalidated list drops the old tail behind the same first page`() = runTest {
        backend = listOf("a", "b", "c", "d")
        mediator.load(LoadType.REFRESH, state)
        append()
        backend = listOf("a", "b", "d")
        listDao.deleteStatesByPrefix(LIST_KEY)

        mediator.load(LoadType.REFRESH, state)

        assertEquals(listOf("a", "b"), listDao.itemIds(LIST_KEY))
    }

    @Test
    fun `append loads the page after the saved ones`() = runTest {
        backend = listOf("a", "b", "c", "d", "e")
        mediator.load(LoadType.REFRESH, state)

        val result = append()

        assertLoaded(result, isEnded = false)
        assertEquals(listOf(1, 2), requestedPages)
        assertEquals(listOf("a", "b", "c", "d"), listDao.itemIds(LIST_KEY))
    }

    @Test
    fun `short page ends the list`() = runTest {
        backend = listOf("a", "b", "c")
        mediator.load(LoadType.REFRESH, state)

        val result = append()

        assertLoaded(result, isEnded = true)
        assertEquals(listOf("a", "b", "c"), listDao.itemIds(LIST_KEY))
    }

    @Test
    fun `append of a list saved to its end asks the backend for nothing`() = runTest {
        backend = listOf("a", "b", "c")
        mediator.load(LoadType.REFRESH, state)
        append()

        val result = append()

        assertLoaded(result, isEnded = true)
        assertEquals(listOf(1, 2), requestedPages)
        assertEquals(listOf("a", "b", "c"), listDao.itemIds(LIST_KEY))
    }

    @Test
    fun `append of a fresh empty list asks the backend for nothing`() = runTest {
        mediator.load(LoadType.REFRESH, state)

        val result = append()

        assertLoaded(result, isEnded = true)
        assertEquals(listOf(1), requestedPages)
    }

    @Test
    fun `list that ends exactly on a page border is asked for its empty page only once`() = runTest {
        backend = listOf("a", "b", "c", "d")
        mediator.load(LoadType.REFRESH, state)
        append()
        val emptyPage = append()

        val result = append()

        assertLoaded(emptyPage, isEnded = true)
        assertLoaded(result, isEnded = true)
        assertEquals(listOf(1, 2, 3), requestedPages)
    }

    @Test
    fun `refresh that finds a longer list lifts the saved end`() = runTest {
        backend = listOf("a", "b")
        mediator.load(LoadType.REFRESH, state)
        append()
        backend = listOf("a", "b", "c", "d")
        mediator.load(LoadType.REFRESH, state)

        append()

        assertEquals(listOf(1, 2, 1, 2), requestedPages)
        assertEquals(listOf("a", "b", "c", "d"), listDao.itemIds(LIST_KEY))
    }

    @Test
    fun `append of a list of whole pages asks for the next page`() = runTest {
        backend = listOf("a", "b", "c", "d")
        mediator.load(LoadType.REFRESH, state)

        append()

        assertEquals(listOf(1, 2), requestedPages)
    }

    @Test
    fun `refresh replaces the head and drops the old tail`() = runTest {
        backend = listOf("a", "b", "c", "d", "e")
        mediator.load(LoadType.REFRESH, state)
        append()
        append()
        backend = listOf("x")

        mediator.load(LoadType.REFRESH, state)

        assertEquals(listOf("x"), listDao.itemIds(LIST_KEY))
    }

    @Test
    fun `failed refresh keeps the saved list and reports the code`() = runTest {
        backend = listOf("a", "b")
        mediator.load(LoadType.REFRESH, state)
        failure = ResponseError(message = "offline", code = ResponseError.DEBUG_ERROR_CODE)

        val result = mediator.load(LoadType.REFRESH, state)

        val error = assertIs<RemoteMediator.MediatorResult.Error>(result)
        val cause = assertIs<ResponseException>(error.throwable)
        assertEquals(ResponseError.DEBUG_ERROR_CODE, cause.code)
        assertEquals(listOf("a", "b"), listDao.itemIds(LIST_KEY))
    }

    @Test
    fun `prepend has nothing to load`() = runTest {
        val result = mediator.load(LoadType.PREPEND, state)

        assertLoaded(result, isEnded = true)
        assertEquals(emptyList(), requestedPages)
    }

    @Test
    fun `refresh runs even when the list is fresh`() = runTest {
        backend = listOf("a", "b")
        listDao.states[LIST_KEY] = 900L

        val result = mediator.load(LoadType.REFRESH, state)

        assertLoaded(result, isEnded = false)
        assertEquals(listOf(1), requestedPages)
    }

    @Test
    fun `refresh with the same items does not write the list again`() = runTest {
        backend = listOf("a", "b", "c", "d", "e")
        mediator.load(LoadType.REFRESH, state)
        append()
        val writes = listDao.insertCalls

        mediator.load(LoadType.REFRESH, state)

        assertEquals(writes, listDao.insertCalls)
        assertEquals(listOf("a", "b"), listDao.itemIds(LIST_KEY).take(2))
    }

    @Test
    fun `refresh with another first page writes the list`() = runTest {
        backend = listOf("a", "b", "c")
        mediator.load(LoadType.REFRESH, state)
        val writes = listDao.insertCalls
        backend = listOf("x", "a", "b")

        mediator.load(LoadType.REFRESH, state)

        assertEquals(writes + 1, listDao.insertCalls)
        assertEquals(listOf("x", "a"), listDao.itemIds(LIST_KEY))
    }

    @Test
    fun `append of a source that has not seen the saved rows asks for nothing`() = runTest {
        backend = listOf("a", "b", "c", "d", "e")
        mediator.load(LoadType.REFRESH, state)

        val result = mediator.load(LoadType.APPEND, state)

        assertLoaded(result, isEnded = false)
        assertEquals(listOf(1), requestedPages)
        assertEquals(listOf("a", "b"), listDao.itemIds(LIST_KEY))
    }

    @Test
    fun `append of a source that shows only a part of the saved rows asks for nothing`() = runTest {
        backend = listOf("a", "b", "c", "d", "e", "f")
        mediator.load(LoadType.REFRESH, state)
        append()

        val result = mediator.load(LoadType.APPEND, stateLoaded(count = 2))

        assertLoaded(result, isEnded = false)
        assertEquals(listOf(1, 2), requestedPages)
    }

    @Test
    fun `append after the rows of the list went under a refresh loads the next page`() = runTest {
        backend = listOf("a", "b", "c", "d", "e", "f")
        mediator.load(LoadType.REFRESH, state)
        append()
        backend = listOf("new") + backend
        mediator.load(LoadType.REFRESH, state)

        mediator.load(LoadType.APPEND, stateLoaded(count = 6))

        assertEquals(listOf(1, 2, 1, 2), requestedPages)
    }

    @Test
    fun `item repeated on the next page does not stop the list`() = runTest {
        backend = listOf("a", "b", "c", "d")
        mediator.load(LoadType.REFRESH, state)
        backend = listOf("new", "a", "b", "c", "d")
        append()

        val result = mediator.load(LoadType.APPEND, stateLoaded(count = 3))

        assertLoaded(result, isEnded = true)
        assertEquals(listOf(1, 2, 3), requestedPages)
        assertEquals(listOf("a", "b", "b", "c", "d"), listDao.itemIds(LIST_KEY))
    }

    /** `MediatorResult.Success` has no `equals`, so its flag is compared. */
    private fun assertLoaded(result: RemoteMediator.MediatorResult, isEnded: Boolean) {
        assertEquals(isEnded, assertIs<RemoteMediator.MediatorResult.Success>(result).endOfPaginationReached)
    }

    private suspend fun append(): RemoteMediator.MediatorResult =
        mediator.load(LoadType.APPEND, stateLoaded(count = listDao.itemIds(LIST_KEY).size))

    private fun stateLoaded(count: Int) = PagingState<Int, String>(
        pages = listOf(PagingSource.LoadResult.Page(data = List(count) { "x$it" }, prevKey = null, nextKey = null)),
        anchorPosition = null,
        config = PagingConfig(pageSize = PAGE_SIZE),
        leadingPlaceholderCount = 0
    )

    private companion object {
        const val LIST_KEY = "test:list"
        const val PAGE_SIZE = 2
    }
}