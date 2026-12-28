package org.kimoteru.wallify.core.designsystem.ui.paging

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class PagingStateTest {

    private val idle = LoadState.NotLoading(endOfPaginationReached = false)
    private val ended = LoadState.NotLoading(endOfPaginationReached = true)

    /** Paging hands its lists over on the main thread, and there is none in a test. */
    @BeforeTest
    fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    /** The saved list is fresh, so the backend is not asked, and the database has not answered yet. */
    @Test
    fun listThatIsStillReadFromTheDatabaseIsNotEmpty() = pagingTest(
        source = LoadStates(refresh = LoadState.Loading, prepend = ended, append = ended),
        mediator = LoadStates(refresh = idle, prepend = ended, append = ended)
    ) { paging ->
        assertTrue(paging.isRefreshing)
        assertFalse(paging.isEmpty)
    }

    @Test
    fun readListWithoutItemsIsEmpty() = pagingTest(
        source = LoadStates(refresh = ended, prepend = ended, append = ended),
        mediator = LoadStates(refresh = idle, prepend = ended, append = ended)
    ) { paging ->
        assertFalse(paging.isRefreshing)
        assertTrue(paging.isEmpty)
    }

    private fun pagingTest(
        source: LoadStates,
        mediator: LoadStates,
        check: (LazyPagingItems<String>) -> Unit
    ) = runComposeUiTest {
        val list = flowOf(
            PagingData.from(emptyList<String>(), sourceLoadStates = source, mediatorLoadStates = mediator)
        )
        lateinit var paging: LazyPagingItems<String>
        setContent { paging = list.collectAsLazyPagingItems() }
        waitForIdle()

        check(paging)
    }
}