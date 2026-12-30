package org.kimoteru.wallify.core.presentation.photo

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingSource
import androidx.paging.PagingState
import androidx.paging.compose.collectAsLazyPagingItems
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.common.response.ResponseException
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.testing.ui.forgetLastPress

/** What a grid with a header shows after its cards. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class StatusItemsTest {

    /** Paging hands its lists over on the main thread, and there is none in a test. */
    @BeforeTest
    fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    @Test
    fun failedNextPageIsAskedForAgain() = runComposeUiTest {
        val pages = Pager(PagingConfig(pageSize = 1)) { NextPageFailingOnce() }.flow
        setContent {
            AppTheme(languageTag = "en") {
                val paging = pages.collectAsLazyPagingItems()
                LazyVerticalStaggeredGrid(StaggeredGridCells.Fixed(1), modifier = Modifier.size(400.dp, 800.dp)) {
                    items(paging.itemCount) { index -> Text(paging[index].orEmpty()) }
                    statusItems(paging = paging, emptyText = "Nothing")
                }
            }
        }
        waitForIdle()

        forgetLastPress()
        onNode(hasClickAction() and hasText("Try again")).performClick()
        waitForIdle()

        onNodeWithText("river").assertIsDisplayed()
    }

    /** The first page comes, the second one fails once and comes when asked again. */
    private class NextPageFailingOnce : PagingSource<Int, String>() {
        /** Whether the second page was already refused. */
        private var isRefused = false

        override fun getRefreshKey(state: PagingState<Int, String>): Int? = null

        override suspend fun load(params: LoadParams<Int>): LoadResult<Int, String> = when {
            params.key == null -> LoadResult.Page(listOf("lake"), prevKey = null, nextKey = 1)
            isRefused -> LoadResult.Page(listOf("river"), prevKey = null, nextKey = null)
            else -> {
                isRefused = true
                LoadResult.Error(ResponseException(ResponseError(message = "down", code = 500)))
            }
        }
    }
}