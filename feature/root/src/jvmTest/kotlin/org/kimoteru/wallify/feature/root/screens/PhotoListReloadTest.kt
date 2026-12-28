package org.kimoteru.wallify.feature.root.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.DpRect
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingSource
import androidx.paging.PagingState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.common.paging.DEFAULT_PAGE_SIZE
import org.kimoteru.wallify.core.presentation.paging.cachedForScreen
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.toCardUi
import org.kimoteru.wallify.feature.feed.presentation.components.FeedComponent
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiState
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedUi

/**
 * The feed over a list that is read anew, like Room does after every write to its tables: a next page, an opened photo.
 * What is on the screen stays there.
 */
@OptIn(ExperimentalTestApi::class)
class PhotoListReloadTest {

    private val cards = List(LIST_SIZE) { index ->
        card(id = "p$index", author = "Author $index").copy(aspectRatio = Ratios[index % Ratios.size])
    }
    private var source: CardSource? = null

    /** The reads after the first one wait for it, so the frames in between are seen. */
    private var gate = CompletableDeferred(Unit)

    @Test
    fun photosOnTheScreenStayWhileTheListIsReadAnew() = screenTest(
        window = TestWindow.Desktop,
        screen = { Feed() }
    ) {
        waitForIdle()
        repeat(6) {
            onRoot().performTouchInput { swipeUp(startY = 800f, endY = 100f, durationMillis = 600) }
            waitForIdle()
        }
        val before = shown()

        gate = CompletableDeferred()
        source?.invalidate()
        waitForIdle()
        assertEquals(before, shown(), "while the list is read")

        gate.complete(Unit)
        waitForIdle()
        assertEquals(before, shown(), "after it is read")
    }

    @Test
    fun wayBackUpMeetsTheSamePhotos() = screenTest(window = TestWindow.Desktop, screen = { Feed() }) {
        waitForIdle()
        repeat(10) {
            onRoot().performTouchInput { swipeUp(startY = 800f, endY = 100f, durationMillis = 600) }
            waitForIdle()
        }

        // Only the photos around the place are read again; the rest of the way up is known already.
        source?.invalidate()
        waitForIdle()
        gate = CompletableDeferred()
        repeat(20) {
            onRoot().performTouchInput { swipeDown(startY = 100f, endY = 800f, durationMillis = 600) }
            waitForIdle()
        }

        // The first card is the photo of the day.
        assertTrue(shown().keys.containsAll((1..6).map { index -> "Author $index" }), "shown: ${shown().keys}")
    }

    /** An opened photo is written to the database, and the list under its screen is read anew. */
    @Test
    fun listReadAnewUnderAnotherScreenIsWhereItWasLeft() {
        var isFeedShown by mutableStateOf(true)

        screenTest(
            window = TestWindow.Desktop,
            screen = {
                val scope = rememberCoroutineScope()
                val photos = remember { pager.flow.cachedForScreen(scope) }
                val screens = rememberSaveableStateHolder()

                if (isFeedShown) screens.SaveableStateProvider("feed") { Feed(photos) }
            }
        ) {
            waitForIdle()
            repeat(6) {
                onRoot().performTouchInput { swipeUp(startY = 800f, endY = 100f, durationMillis = 600) }
                waitForIdle()
            }
            val before = shown()

            isFeedShown = false
            waitForIdle()
            gate = CompletableDeferred()
            source?.invalidate()
            waitForIdle()

            isFeedShown = true
            waitForIdle()
            assertEquals(before, shown(), "while the list is read")

            gate.complete(Unit)
            waitForIdle()
            assertEquals(before, shown(), "after it is read")
        }
    }

    private fun SkikoComposeUiTest.shown(): Map<String, DpRect> = cards
        .mapNotNull { card -> card.author?.name }
        .associateWith { name -> onAllNodes(hasContentDescription(name)) }
        .filterValues { nodes -> nodes.fetchSemanticsNodes().isNotEmpty() }
        .mapValues { (_, nodes) -> nodes.onFirst().getUnclippedBoundsInRoot() }
        .filterValues { bounds -> bounds.bottom.value > 0f && bounds.top.value < TestWindow.Desktop.height }

    private val pager = Pager(
        config = PagingConfig(
            pageSize = DEFAULT_PAGE_SIZE,
            prefetchDistance = 3,
            initialLoadSize = DEFAULT_PAGE_SIZE,
            enablePlaceholders = true
        ),
        pagingSourceFactory = { CardSource().also { source = it } }
    )

    @Composable
    private fun Feed(cards: Flow<PagingData<PhotoCardUi>> = pager.flow) = FeedUi(
        component = object : FeedComponent {
            override val canNavigateBack = false
            override val photos = cards
            override val collections = loaded(collectionCard("7", "Sea"))
            override val users = loaded(user().toCardUi())
            override val topics = loaded(topicCard("nature", "Nature"))
            override val showcase = loaded(collectionCard("9", "City"))

            @Composable
            override fun getUiState() = UiState()
        }
    )

    /** Answers like the source of Room: by offsets, with the number of the rows around. */
    private inner class CardSource : PagingSource<Int, PhotoCardUi>() {

        override suspend fun load(params: LoadParams<Int>): LoadResult<Int, PhotoCardUi> {
            gate.await()

            val offset = (params.key ?: 0).coerceAtLeast(0)
            val isPrepend = params is LoadParams.Prepend
            val from = if (isPrepend) (offset - params.loadSize).coerceAtLeast(0) else offset
            val to = if (isPrepend) offset else (offset + params.loadSize).coerceAtMost(LIST_SIZE)

            return LoadResult.Page(
                data = cards.subList(from, to),
                prevKey = from.takeIf { it > 0 },
                nextKey = to.takeIf { it < LIST_SIZE },
                itemsBefore = from,
                itemsAfter = LIST_SIZE - to
            )
        }

        override fun getRefreshKey(state: PagingState<Int, PhotoCardUi>): Int? =
            state.anchorPosition?.let { anchor -> (anchor - state.config.initialLoadSize / 2).coerceAtLeast(0) }
    }

    private companion object {
        const val LIST_SIZE = 200
        val Ratios = listOf(0.66f, 1.5f, 0.8f, 1f, 0.6f, 1.33f, 0.75f)
    }
}