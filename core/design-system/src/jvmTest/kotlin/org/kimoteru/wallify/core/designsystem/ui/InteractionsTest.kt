package org.kimoteru.wallify.core.designsystem.ui

import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.InspectableValue
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingSource
import androidx.paging.PagingState
import androidx.paging.compose.collectAsLazyPagingItems
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.common.response.ResponseException
import org.kimoteru.wallify.core.designsystem.componentTest
import org.kimoteru.wallify.core.designsystem.press
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassSnackbar
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.designsystem.ui.icon.animatedIcon
import org.kimoteru.wallify.core.designsystem.ui.icon.iconMotionScope
import org.kimoteru.wallify.core.designsystem.ui.paging.PagingStaggeredInsert
import org.kimoteru.wallify.core.designsystem.ui.paging.pagingItemsWithInsert
import org.kimoteru.wallify.core.designsystem.ui.photo.KeyboardBringIntoView
import org.kimoteru.wallify.core.designsystem.ui.photo.PagingPhotoGrid
import org.kimoteru.wallify.core.designsystem.ui.shimmer.ShimmerBox
import org.kimoteru.wallify.core.designsystem.ui.zoom.ZoomState
import org.kimoteru.wallify.core.designsystem.ui.zoom.zoomGestures
import org.kimoteru.wallify.core.designsystem.ui.zoom.zoomViewport

/** What components do on a press, a key and a double tap. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class InteractionsTest {

    /** Paging hands its lists over on the main thread, and there is none in a test. */
    @BeforeTest
    fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    @Test
    fun doubleTapEnlargesThePhotoAndTheNextOneReturnsIt() {
        val state = ZoomState()

        componentTest(
            content = {
                Box(modifier = Modifier.testTag("photo").size(200.dp).zoomGestures(state).zoomViewport(state))
            }
        ) {
            doubleTap()
            assertTrue(state.isZoomed)

            doubleTap()
            assertFalse(state.isZoomed)
        }
    }

    @Test
    fun snackbarOffersToRepeat() {
        var repeats = 0

        componentTest(
            content = { GlassSnackbar(message = "No answer", actionLabel = "Retry", onAction = { repeats++ }) }
        ) {
            onNodeWithText("No answer").assertIsDisplayed()

            press("Retry")

            assertEquals(1, repeats)
        }
    }

    @Test
    fun extraItemStandsAtItsPlaceAmongTheCards() {
        val ended = LoadState.NotLoading(endOfPaginationReached = true)
        val list = flowOf(PagingData.from(listOf("a", "b", "c"), LoadStates(ended, ended, ended)))

        componentTest(
            content = {
                val paging = list.collectAsLazyPagingItems()
                LazyVerticalStaggeredGrid(StaggeredGridCells.Fixed(1)) {
                    pagingItemsWithInsert(
                        paging = paging,
                        insert = PagingStaggeredInsert(
                            globalIndex = 2,
                            span = StaggeredGridItemSpan.FullLine,
                            content = { Text("banner") }
                        ),
                        itemKey = { index -> paging.peek(index) ?: index }
                    ) { index -> Text(paging[index].orEmpty()) }
                }
            }
        ) {
            val shown = listOf("a", "b", "c", "banner").sortedBy { onNodeWithText(it).getUnclippedBoundsInRoot().top }

            assertEquals(listOf("a", "b", "banner", "c"), shown)
        }
    }

    @Test
    fun failedListIsAskedForAgain() {
        val pages = Pager(PagingConfig(pageSize = 1)) { FailingOnce() }.flow

        componentTest(
            content = {
                PagingPhotoGrid(
                    paging = pages.collectAsLazyPagingItems(),
                    itemKey = { it },
                    emptyText = "Nothing",
                    refreshRetries = emptySet(),
                    onRefreshError = { _, _, _ -> },
                    onRefreshRetried = {}
                ) { Text(it) }
            }
        ) {
            press("Try again")

            onNodeWithText("lake").assertIsDisplayed()
        }
    }

    @Test
    fun failedNextPageIsShownUnderTheListAndAskedForAgain() {
        val pages = Pager(PagingConfig(pageSize = 1)) { NextPageFailingOnce() }.flow

        componentTest(
            content = {
                PagingPhotoGrid(
                    paging = pages.collectAsLazyPagingItems(),
                    itemKey = { it },
                    emptyText = "Nothing",
                    refreshRetries = emptySet(),
                    onRefreshError = { _, _, _ -> },
                    onRefreshRetried = {}
                ) { Text(it) }
            }
        ) {
            onNodeWithText("Error 500", substring = true).assertIsDisplayed()

            press("Try again")

            onNodeWithText("river").assertIsDisplayed()
            onNodeWithText("Try again").assertDoesNotExist()
        }
    }

    /** A card under the mouse stays where it is, and the keyboard brings the next one into view. */
    @Test
    fun listMovesToAFocusedCardOnlyAfterAKey() {
        val spec = KeyboardBringIntoView(object : BringIntoViewSpec {
            override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float) = 100f
        })
        val focus = FocusRequester()

        componentTest(
            content = {
                Box(modifier = spec.modifier.testTag("list").focusRequester(focus).focusable().fillMaxSize())
            }
        ) {
            onNodeWithTag("list").performClick()
            assertEquals(0f, spec.calculateScrollDistance(offset = 0f, size = 1f, containerSize = 1f))

            runOnIdle { focus.requestFocus() }
            onNodeWithTag("list").performKeyInput { pressKey(Key.Tab) }
            assertEquals(100f, spec.calculateScrollDistance(offset = 0f, size = 1f, containerSize = 1f))
        }
    }

    /** The Layout Inspector shows our own modifiers by these names. */
    @Test
    fun modifiersAreNamedForTheInspector() = componentTest(
        content = {
            Row(modifier = Modifier.testTag("scope").iconMotionScope()) {
                Box(
                    modifier = Modifier
                        .testTag("icon")
                        .size(20.dp)
                        .animatedIcon(AppIcons.Download, Color.Red, isActive = false, isLooping = false)
                )
                ShimmerBox(modifier = Modifier.testTag("shimmer").size(20.dp))
            }
        }
    ) {
        assertTrue("iconMotionScope" in modifierNames("scope"))
        assertTrue("animatedIcon" in modifierNames("icon"))
        assertTrue("shimmer" in modifierNames("shimmer"))
    }

    private fun ComposeUiTest.modifierNames(tag: String): List<String?> =
        onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().layoutInfo.getModifierInfo()
            .map { info -> (info.modifier as? InspectableValue)?.nameFallback }

    private fun ComposeUiTest.doubleTap() {
        onNodeWithTag("photo").performTouchInput { doubleClick() }
        waitForIdle()
    }

    private class FailingOnce : PagingSource<Int, String>() {
        private var isAsked = false

        override fun getRefreshKey(state: PagingState<Int, String>): Int? = null

        override suspend fun load(params: LoadParams<Int>): LoadResult<Int, String> =
            if (isAsked) {
                LoadResult.Page(listOf("lake"), prevKey = null, nextKey = null)
            } else {
                isAsked = true
                LoadResult.Error(ResponseException(ResponseError(message = "down", code = 500)))
            }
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