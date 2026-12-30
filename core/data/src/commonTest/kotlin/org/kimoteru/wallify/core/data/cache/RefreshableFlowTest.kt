package org.kimoteru.wallify.core.data.cache

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.data.prefs.FakeDataStorePrefs
import org.kimoteru.wallify.core.testing.fake.FakeTimeProvider
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes

class RefreshableFlowTest {

    private val listDao = FakeListDao()
    private val time = FakeTimeProvider(now = 1_000_000L)
    private val budget = RequestBudget(preferences = FakeDataStorePrefs(), time = time)
    private val loader = CacheLoader(listDao = listDao, budget = budget, time = time, transaction = { it() })
    private val cache = testBackendCache(loader)
    private val database = MutableStateFlow<String?>(null)
    private val databaseList = MutableStateFlow<List<String>>(emptyList())
    private var answer: Response<String> = Response.Success("remote")
    private var listAnswer: Response<List<String>> = Response.Success(listOf("remote"))
    private var requests = 0

    private fun item(policy: LoadPolicy = LoadPolicy.Background) = cache.refreshableFlow(
        entry = CacheEntry(ITEM_KEY, TTL, policy),
        source = ItemSource(
            roomFlow = { database },
            remoteCall = {
                requests++
                answer
            },
            save = { remote -> database.value = remote },
            toDomain = { it.uppercase() }
        )
    )

    private fun list() = cache.refreshableListFlow(
        entry = CacheEntry(LIST_KEY, TTL),
        source = ListSource(
            roomFlow = { databaseList },
            remoteCall = {
                requests++
                listAnswer
            },
            save = { remote -> databaseList.value = remote },
            toDomain = { it.uppercase() }
        )
    )

    @Test
    fun `nothing saved shows loading and then the answer of the backend through the database`() = runTest {
        val emitted = mutableListOf<Resource<String>>()
        backgroundScope.launch { item().toList(emitted) }

        runCurrent()

        assertEquals(listOf(Resource.Loading, Resource.Success("REMOTE")), emitted)
        assertEquals("remote", database.value)
    }

    @Test
    fun `saved row is shown at once and replaced by the fresh answer`() = runTest {
        database.value = "saved"
        val emitted = mutableListOf<Resource<String>>()
        backgroundScope.launch { item().toList(emitted) }

        runCurrent()

        assertEquals(listOf<Resource<String>>(Resource.Success("SAVED"), Resource.Success("REMOTE")), emitted)
    }

    @Test
    fun `old row is not refreshed once the background has spent its hour`() = runTest {
        saveOldRow()
        repeat(5) { budget.tryTake() }

        backgroundScope.launch { item().toList(mutableListOf()) }
        runCurrent()

        assertEquals(0, requests)
        assertEquals("saved", database.value)
    }

    @Test
    fun `old row opened by the user is refreshed whatever the background has spent`() = runTest {
        saveOldRow()
        repeat(5) { budget.tryTake() }

        backgroundScope.launch { item(LoadPolicy.OpenedByUser).toList(mutableListOf()) }
        runCurrent()

        assertEquals("remote", database.value)
    }

    @Test
    fun `opening by the user takes nothing from the background`() = runTest {
        backgroundScope.launch { item(LoadPolicy.OpenedByUser).toList(mutableListOf()) }
        runCurrent()

        assertEquals(1, requests)
        assertEquals(5, List(6) { budget.tryTake() }.count { it })
    }

    @Test
    fun `row a list has saved is enough when it is loaded once only`() = runTest {
        database.value = "saved"

        backgroundScope.launch { item(LoadPolicy.OnceOnly).toList(mutableListOf()) }
        runCurrent()
        assertEquals(0, requests)

        database.value = null
        backgroundScope.launch { item(LoadPolicy.OnceOnly).toList(mutableListOf()) }
        runCurrent()
        assertEquals(1, requests)
    }

    @Test
    fun `missing row is loaded even without a place in the hour`() = runTest {
        repeat(5) { budget.tryTake() }

        backgroundScope.launch { item().toList(mutableListOf()) }
        runCurrent()

        assertEquals("remote", database.value)
    }

    private suspend fun saveOldRow() {
        database.value = "saved"
        loader.markLoaded(ITEM_KEY)
        time.now += TTL.inWholeMilliseconds
    }

    @Test
    fun `failing backend keeps the saved row and reports nothing`() = runTest {
        database.value = "saved"
        answer = failure()
        val emitted = mutableListOf<Resource<String>>()
        backgroundScope.launch { item().toList(emitted) }

        runCurrent()

        assertEquals(listOf<Resource<String>>(Resource.Success("SAVED")), emitted)
    }

    @Test
    fun `failing backend without a saved row reports the error`() = runTest {
        answer = failure()
        val emitted = mutableListOf<Resource<String>>()
        backgroundScope.launch { item().toList(emitted) }

        runCurrent()

        assertEquals(listOf<Resource<String>>(Resource.Loading, Resource.Error(ERROR)), emitted)
    }

    @Test
    fun `later change of the row reaches the screen`() = runTest {
        database.value = "saved"
        val emitted = mutableListOf<Resource<String>>()
        backgroundScope.launch { item().toList(emitted) }
        runCurrent()

        database.value = "changed elsewhere"
        runCurrent()

        assertEquals(Resource.Success("CHANGED ELSEWHERE"), emitted.last())
    }

    @Test
    fun `collecting again while the item is fresh does not ask the backend`() = runTest {
        backgroundScope.launch { item().toList(mutableListOf()) }
        runCurrent()
        time.now += 1.minutes.inWholeMilliseconds

        val emitted = mutableListOf<Resource<String>>()
        backgroundScope.launch { item().toList(emitted) }
        runCurrent()

        assertEquals(1, requests)
        assertEquals(listOf<Resource<String>>(Resource.Success("REMOTE")), emitted)
    }

    @Test
    fun `collecting again after the ttl asks the backend again`() = runTest {
        backgroundScope.launch { item().toList(mutableListOf()) }
        runCurrent()
        time.now += TTL.inWholeMilliseconds + 1

        backgroundScope.launch { item().toList(mutableListOf()) }
        runCurrent()

        assertEquals(2, requests)
    }

    @Test
    fun `item made stale is requested again`() = runTest {
        backgroundScope.launch { item().toList(mutableListOf()) }
        runCurrent()
        listDao.deleteStatesByPrefix("item:")

        backgroundScope.launch { item().toList(mutableListOf()) }
        runCurrent()

        assertEquals(2, requests)
    }

    @Test
    fun `fresh age without a saved row still asks the backend`() = runTest {
        listDao.states[ITEM_KEY] = time.now

        backgroundScope.launch { item().toList(mutableListOf()) }
        runCurrent()

        assertEquals(1, requests)
    }

    @Test
    fun `failed request does not make the item fresh`() = runTest {
        database.value = "saved"
        answer = failure()
        backgroundScope.launch { item().toList(mutableListOf()) }
        runCurrent()

        backgroundScope.launch { item().toList(mutableListOf()) }
        runCurrent()

        assertEquals(2, requests)
    }

    @Test
    fun `list answers through the database`() = runTest {
        val emitted = mutableListOf<Resource<List<String>>>()
        backgroundScope.launch { list().toList(emitted) }

        runCurrent()

        assertEquals(listOf(Resource.Loading, Resource.Success(listOf("REMOTE"))), emitted)
    }

    @Test
    fun `empty answer of the backend is an empty list and not an endless loading`() = runTest {
        listAnswer = Response.Success(emptyList())
        val emitted = mutableListOf<Resource<List<String>>>()
        backgroundScope.launch { list().toList(emitted) }

        runCurrent()

        assertEquals(listOf(Resource.Loading, Resource.Success(emptyList())), emitted)
    }

    @Test
    fun `fresh empty list is shown at once without a request`() = runTest {
        listDao.states[LIST_KEY] = time.now
        val emitted = mutableListOf<Resource<List<String>>>()
        backgroundScope.launch { list().toList(emitted) }

        runCurrent()

        assertEquals(0, requests)
        assertEquals(listOf<Resource<List<String>>>(Resource.Success(emptyList())), emitted)
    }

    @Test
    fun `fresh saved list does not ask the backend`() = runTest {
        databaseList.value = listOf("saved")
        listDao.states[LIST_KEY] = time.now
        val emitted = mutableListOf<Resource<List<String>>>()
        backgroundScope.launch { list().toList(emitted) }

        runCurrent()

        assertEquals(0, requests)
        assertEquals(listOf<Resource<List<String>>>(Resource.Success(listOf("SAVED"))), emitted)
    }

    @Test
    fun `failing backend without a saved list reports the error`() = runTest {
        listAnswer = failure()
        val emitted = mutableListOf<Resource<List<String>>>()
        backgroundScope.launch { list().toList(emitted) }

        runCurrent()

        assertEquals(listOf<Resource<List<String>>>(Resource.Loading, Resource.Error(ERROR)), emitted)
    }

    private fun failure(): Response.Error = Response.Error(ERROR)

    private companion object {
        const val ITEM_KEY = "item:test"
        const val LIST_KEY = "list:test"
        val TTL = 5.minutes
        val ERROR = ResponseError(message = "offline", code = ResponseError.DEBUG_ERROR_CODE)
    }
}