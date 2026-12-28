package org.kimoteru.wallify.core.designsystem.ui.paging

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.common.response.ResponseException
import org.kimoteru.wallify.core.designsystem.componentTest
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppDurationAnim

@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class RefreshEffectsTest {

    private val idle = LoadState.NotLoading(endOfPaginationReached = false)

    /** Paging hands its lists over on the main thread, and there is none in a test. */
    @BeforeTest
    fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    @Test
    fun refreshedListIsShownFromItsTop() {
        val state = LazyStaggeredGridState()
        val pages = MutableStateFlow(page(idle))

        componentTest(
            content = {
                val paging = pages.collectAsLazyPagingItems()
                ScrollToTopOnRefreshEffect(paging, state)
                LazyVerticalStaggeredGrid(StaggeredGridCells.Fixed(1), state = state) {
                    items(paging.itemCount) { Text(modifier = Modifier.height(100.dp), text = "$it") }
                }
            }
        ) {
            waitForIdle()
            runOnIdle { runBlocking { state.scrollToItem(10) } }
            waitForIdle()
            assertEquals(10, state.firstVisibleItemIndex)

            pages.value = page(LoadState.Loading)
            waitForIdle()
            pages.value = page(idle)
            waitForIdle()
            assertEquals(0, state.firstVisibleItemIndex)
        }
    }

    @Test
    fun failedListIsToldAndAnswersTheRepeat() {
        var retries by mutableStateOf(emptySet<Long>())
        val failures = mutableListOf<Pair<Long, ResponseError?>>()
        val repeated = mutableListOf<Long>()
        val error = ResponseError(message = "down", code = 500)
        val pages = MutableStateFlow(page(LoadState.Error(ResponseException(error))))

        componentTest(
            content = {
                RefreshErrorEffect(
                    paging = pages.collectAsLazyPagingItems(),
                    retryLists = retries,
                    onChange = { key, failure, hasItems -> if (hasItems) failures += key to failure },
                    onRetried = { key -> repeated += key }
                )
            }
        ) {
            waitForIdle()
            val (key, failure) = failures.last()
            assertEquals(error, failure)

            retries = setOf(key)
            waitForIdle()
            assertEquals(listOf(key), repeated)
        }
    }

    /** The user makes the transitions slower or turns them off; the pace of a loader stays. */
    @Test
    fun speedOfTheUserChangesOnlyTheTransitions() {
        val usual = AppDurationAnim()

        val slow = usual.scaled(2f)
        assertEquals(usual.small * 2, slow.small)
        assertEquals(usual.medium * 2, slow.medium)
        assertEquals(usual.large, slow.large)
        assertEquals(0, usual.scaled(0f).small)
        assertTrue(usual.scaled(0f).large > 0)
    }

    private fun page(refresh: LoadState) = PagingData.from(
        data = List(30) { "$it" },
        sourceLoadStates = LoadStates(refresh = idle, prepend = idle, append = idle),
        mediatorLoadStates = LoadStates(refresh = refresh, prepend = idle, append = idle)
    )
}