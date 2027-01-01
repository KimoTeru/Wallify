package org.kimoteru.wallify.feature.root.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Dp
import androidx.paging.PagingData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppPaddings
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppSizes
import org.kimoteru.wallify.core.designsystem.ui.window.WindowCaption
import org.kimoteru.wallify.core.model.photo.ContentFilter
import org.kimoteru.wallify.core.model.photo.PhotoColor
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.SearchOrder
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.toCardUi
import org.kimoteru.wallify.core.presentation.topic.TopicCardUi
import org.kimoteru.wallify.core.testing.ui.forgetLastPress
import org.kimoteru.wallify.feature.feed.presentation.components.FeedComponent
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.SearchFilters
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.Tab
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiEvent
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiState
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedUi

@OptIn(ExperimentalTestApi::class)
class FeedScreenTest {

    private val events = RecordedEvents()

    @Test
    fun photoOpens() = screenTest(screen = { Feed() }) {
        press("Kim")

        events.assertNext(UiEvent.OpenPhoto(card("p1", "Kim")))
    }

    @Test
    fun everyTileOverTheFeedOpensWhatItShows() = screenTest(
        window = TestWindow.Tablet,
        screen = { Feed(UiState()) }
    ) {
        mapOf(
            "Kim" to UiEvent.OpenPhoto(card("p1", "Kim")),
            "Nature" to UiEvent.OpenTopic("nature"),
            "Teal" to UiEvent.OpenColor(PhotoColor.Teal),
            "City" to UiEvent.OpenCollection("9")
        ).forEach { (name, event) ->
            press(name)

            events.assertNext(event)
        }
    }

    @Test
    fun noTileIsPastTheEdge() = TestWindow.entries.forEach { window ->
        val topics = List(20) { index -> topicCard("topic-$index", "Topic $index") }
        val showcase = List(20) { index -> collectionCard("$index", "Collection $index") }

        screenTest(window = window, height = 1400f, screen = { Feed(topics = topics, showcase = showcase) }) {
            val drawn = (topics.map { it.title } + showcase.map { it.title }).filter { name ->
                onAllNodes(hasText(name)).fetchSemanticsNodes().isNotEmpty()
            }
            assertTrue(drawn.count { name -> name.startsWith("Topic") } >= 2, "$window: $drawn")
            assertTrue(drawn.count { name -> name.startsWith("Collection") } >= 2, "$window: $drawn")

            (ColorNames + drawn).forEach { name ->
                val tile = control(name).getUnclippedBoundsInRoot()

                assertTrue(tile.left >= Dp(0f) && tile.right <= Dp(window.width), "$name in $window: $tile")
                assertTrue(tile.right - tile.left >= Dp(48f), "$name in $window is narrow: $tile")
            }
        }
    }

    @Test
    fun lastTilesLeadToTheRest() = TestWindow.entries.forEach { window ->
        val topics = List(20) { index -> topicCard("topic-$index", "Topic $index") }
        val showcase = List(20) { index -> collectionCard("$index", "Collection $index") }

        screenTest(window = window, height = 1400f, screen = { Feed(topics = topics, showcase = showcase) }) {
            press("All topics")
            events.assertNext(UiEvent.ToggleTopics)

            press("All collections")
            events.assertNext(UiEvent.OpenCollections)
        }
    }

    @Test
    fun unfoldedTopicsAreAllThereOnce() = TestWindow.entries.forEach { window ->
        val topics = List(20) { index -> topicCard("topic-$index", "Topic $index") }

        screenTest(
            window = window,
            height = 2400f,
            screen = { Feed(state = UiState(isTopicsExpanded = true), topics = topics) }
        ) {
            topics.forEach { topic -> onAllNodesWithText(topic.title).assertCountEquals(1) }

            press("Show less")
            events.assertNext(UiEvent.ToggleTopics)
        }
    }

    @Test
    fun fewTopicsNeedNoTileForTheRest() = screenTest(screen = { Feed() }) {
        onAllNodesWithText("All topics").assertCountEquals(0)
        onAllNodesWithText("All collections").assertCountEquals(0)
    }

    @Test
    fun photosOfTheFeedStayCloseUnderTheTiles() = screenTest(height = 1400f, screen = { Feed() }) {
        val photoOfTheDay = control("Kim").getUnclippedBoundsInRoot()
        val firstPhoto = control("Lee").getUnclippedBoundsInRoot()

        assertTrue(firstPhoto.top - photoOfTheDay.bottom <= Dp(400f), "$photoOfTheDay, $firstPhoto")
    }

    @Test
    fun searchIsTypedAndSentWithTheKeyboard() = screenTest(screen = { Feed() }) {
        control("Search photos").performTextInput("s")
        waitForIdle()
        events.assertNext(UiEvent.UpdateQuery("s"))

        control("s").performImeAction()
        events.assertNext(UiEvent.Search)
    }

    @Test
    fun searchIsCleared() = screenTest(screen = { Feed(UiState(queryInput = "sea", query = "sea")) }) {
        press("Clear")

        events.assertNext(UiEvent.ClearQuery)
    }

    @Test
    fun filtersOpen() = screenTest(screen = { Feed() }) {
        press("Search filters")

        events.assertNext(UiEvent.ShowFilters)
    }

    @Test
    fun emptyListSaysSo() = screenTest(screen = { Feed(photos = loaded()) }) {
        onNodeWithText("No photos here yet").assertIsDisplayed()
    }

    @Test
    fun failedListNamesTheErrorAndOffersARepeat() = screenTest(
        height = 1400f,
        screen = { Feed(photos = failed()) }
    ) {
        onNodeWithText("Server error").assertIsDisplayed()
        control("Try again").assertIsDisplayed()
    }

    @Test
    fun everyFilterSendsItsChoice() = screenTest(
        window = TestWindow.Tablet,
        height = 1200f,
        // Over the results of a search: the tiles of the home screen are named by the same colors.
        screen = { Feed(Searching.copy(isVisibleFilters = true)) }
    ) {
        mapOf(
            "Landscape" to UiEvent.ToggleOrientation(PhotoOrientation.Landscape),
            "Portrait" to UiEvent.ToggleOrientation(PhotoOrientation.Portrait),
            "Squarish" to UiEvent.ToggleOrientation(PhotoOrientation.Squarish),
            "Black and white" to UiEvent.ToggleColor(PhotoColor.BlackAndWhite),
            "Black" to UiEvent.ToggleColor(PhotoColor.Black),
            "White" to UiEvent.ToggleColor(PhotoColor.White),
            "Yellow" to UiEvent.ToggleColor(PhotoColor.Yellow),
            "Orange" to UiEvent.ToggleColor(PhotoColor.Orange),
            "Red" to UiEvent.ToggleColor(PhotoColor.Red),
            "Purple" to UiEvent.ToggleColor(PhotoColor.Purple),
            "Magenta" to UiEvent.ToggleColor(PhotoColor.Magenta),
            "Green" to UiEvent.ToggleColor(PhotoColor.Green),
            "Teal" to UiEvent.ToggleColor(PhotoColor.Teal),
            "Blue" to UiEvent.ToggleColor(PhotoColor.Blue),
            "Relevant" to UiEvent.SelectOrder(SearchOrder.Relevant),
            "Latest" to UiEvent.SelectOrder(SearchOrder.Latest),
            "Standard" to UiEvent.SelectContentFilter(ContentFilter.Low),
            "Strict" to UiEvent.SelectContentFilter(ContentFilter.High),
            "Reset" to UiEvent.ResetFilters
        ).forEach { (name, event) ->
            press(name)
            events.assertNext(event)
        }
    }

    /** The filters are behind a button, and the list alone does not tell that it is a filtered one. */
    @Test
    fun buttonOfTheFiltersCountsTheChosenOnes() = screenTest(
        screen = {
            Feed(Searching.copy(filters = SearchFilters(color = PhotoColor.Green, order = SearchOrder.Latest)))
        }
    ) {
        onNodeWithText("2").assertIsDisplayed()
    }

    @Test
    fun chosenFiltersAreMarked() = screenTest(
        window = TestWindow.Tablet,
        height = 1200f,
        screen = {
            Feed(
                Searching.copy(
                    isVisibleFilters = true,
                    draftFilters = SearchFilters(color = PhotoColor.Green, order = SearchOrder.Latest)
                )
            )
        }
    ) {
        control("Green").assertIsSelected()
        control("Blue").assertIsNotSelected()
        control("Latest").assertIsSelected()
        control("Standard").assertIsSelected()
    }

    @Test
    fun applyClosesTheFilters() = screenTest(
        window = TestWindow.Tablet,
        screen = { Feed(UiState(isVisibleFilters = true)) }
    ) {
        press("Apply")

        events.assertNext(UiEvent.ApplyFilters, UiEvent.HideFilters)
    }

    @Test
    fun crossClosesTheFilters() = screenTest(screen = { Feed(UiState(isVisibleFilters = true)) }) {
        press("Close")

        events.assertNext(UiEvent.HideFilters)
    }

    @Test
    fun tapOutsideClosesTheFilters() = screenTest(
        window = TestWindow.Tablet,
        screen = { Feed(UiState(isVisibleFilters = true)) }
    ) {
        forgetLastPress()
        onRoot().performTouchInput { click(Offset(5f, 5f)) }
        waitForIdle()

        events.assertNext(UiEvent.HideFilters)
    }

    @Test
    fun swipeDownClosesTheFilters() = screenTest(screen = { Feed(UiState(isVisibleFilters = true)) }) {
        onNodeWithText("Search filters").performTouchInput { swipeDown(startY = centerY, endY = centerY + 300f) }
        waitForIdle()

        events.assertNext(UiEvent.HideFilters)
    }

    @Test
    fun shortDragLeavesTheFiltersOpen() = screenTest(screen = { Feed(UiState(isVisibleFilters = true)) }) {
        onNodeWithText("Search filters").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 40f, durationMillis = 1_000)
        }
        waitForIdle()

        events.assertNext()
        control("Apply").assertIsDisplayed()
    }

    /** The gap between the panel and the controls in its corners is the same on both sides, so the corners match. */
    @Test
    fun cornerControlsKeepTheSameDistanceToBothEdges() = screenTest(
        window = TestWindow.Tablet,
        screen = { Feed(UiState(isVisibleFilters = true)) }
    ) {
        val panel = onNode(isDialog()).getUnclippedBoundsInRoot()
        val close = control("Close").getUnclippedBoundsInRoot()
        val apply = control("Apply").getUnclippedBoundsInRoot()

        assertEquals(panel.right - close.right, close.top - panel.top)
        assertEquals(panel.right - apply.right, panel.bottom - apply.bottom)
    }

    @Test
    fun applyIsReachedInAShortWindowWithALargeFont() = screenTest(
        window = TestWindow.Short,
        fontScale = 2f,
        screen = { Feed(UiState(isVisibleFilters = true)) }
    ) {
        repeat(3) { onRoot().performTouchInput { swipeUp(startY = centerY, endY = 0f) } }
        control("Strict").assertIsDisplayed()

        press("Apply")

        events.assertNext(UiEvent.ApplyFilters, UiEvent.HideFilters)
    }

    @Test
    fun feedHasNoTabsAndNoBackButton() = screenTest(screen = { Feed() }) {
        onNodeWithText("Authors").assertDoesNotExist()
        onNodeWithContentDescription("Back").assertDoesNotExist()
    }

    @Test
    fun tabsOfTheResultsAreSwitched() = screenTest(screen = { Feed(Searching) }) {
        control("Photos").assertIsSelected()

        press("Collections")
        press("Authors")

        events.assertNext(UiEvent.SelectTab(Tab.Collections), UiEvent.SelectTab(Tab.Users))
    }

    /** The window buttons take one corner: the search must not move aside from the tabs under it. */
    @Test
    fun searchAndTabsStandInTheMiddleOfTheWindow() {
        val corner = AppSizes().avatar.profile

        listOf(TestWindow.Tablet, TestWindow.Desktop).forEach { window ->
            listOf(WindowCaption(startWidth = corner), WindowCaption(endWidth = corner)).forEach { caption ->
                screenTest(window = window, windowCaption = caption, screen = { Feed(Searching) }) {
                    val firstTab = control("Photos").getUnclippedBoundsInRoot()
                    val lastTab = control("Authors").getUnclippedBoundsInRoot()
                    val filters = control("Search filters").getUnclippedBoundsInRoot()

                    assertEquals(Dp(window.width), firstTab.left + lastTab.right, "$window $caption")
                    assertEquals(lastTab.right + AppPaddings().smallExtra, filters.right, "$window $caption")
                }
            }
        }
    }

    /** Windows: three buttons at the end and the menu at the start leave no room between them in a narrow window. */
    @Test
    fun searchOfANarrowWindowStandsUnderItsButtons() {
        val sizes = AppSizes().window
        val caption = WindowCaption(
            height = sizes.titleBarHeight,
            startWidth = sizes.titleButtonWidth,
            endWidth = sizes.titleButtonWidth * 3
        )

        screenTest(windowCaption = caption, screen = { Feed(UiState()) }) {
            val search = onNode(hasSetTextAction()).getUnclippedBoundsInRoot()
            val filters = control("Search filters").getUnclippedBoundsInRoot()

            assertTrue(filters.top >= caption.height)
            assertTrue(search.right - search.left > Dp(TestWindow.Phone.width / 2))
        }
    }

    @Test
    fun foundCollectionOpens() = screenTest(screen = { Feed(Searching.copy(selectedTab = Tab.Collections)) }) {
        press("Sea")

        events.assertNext(UiEvent.OpenCollection("7"))
    }

    @Test
    fun foundAuthorOpensAndThePhotoFiltersAreHidden() = screenTest(
        screen = { Feed(Searching.copy(selectedTab = Tab.Users)) }
    ) {
        onNodeWithContentDescription("Search filters").assertDoesNotExist()

        press("Jane Example")

        events.assertNext(UiEvent.OpenUser("jane"))
    }

    @Test
    fun searchOfATagIsLeftWithItsBackButton() = screenTest(
        screen = { Feed(Searching, canNavigateBack = true) }
    ) {
        press("Back")

        events.assertNext(BaseContract.UiEvent.NavigateBack)
    }

    @Test
    fun searchOfTheFeedIsLeftWithTheSameEvent() = screenTest(screen = { Feed(Searching) }) {
        press("Back")

        events.assertNext(BaseContract.UiEvent.NavigateBack)
    }

    @Composable
    private fun Feed(
        state: UiState = UiState(),
        photos: Flow<PagingData<PhotoCardUi>> = loaded(card("p1", "Kim"), card("p2", "Lee")),
        topics: List<TopicCardUi> = listOf(topicCard("nature", "Nature")),
        showcase: List<CollectionCardUi> = listOf(collectionCard("9", "City")),
        canNavigateBack: Boolean = false
    ) {
        FeedUi(
            component = object : FeedComponent {
                override val canNavigateBack = canNavigateBack
                override val photos = photos
                override val collections = loaded(collectionCard("7", "Sea"))
                override val users = loaded(user().toCardUi())
                override val topics = loaded(*topics.toTypedArray())
                override val showcase = loaded(*showcase.toTypedArray())

                @Composable
                override fun getUiState(): UiState = state

                override fun obtainUiEvent(event: UiEvent) {
                    events.add(event)
                }

                override fun obtainBaseEvent(baseEvent: BaseContract.UiEvent) = events.add(baseEvent)
            }
        )
    }

    private companion object {
        val Searching = UiState(queryInput = "sea", query = "sea")

        val ColorNames = listOf(
            "Black and white", "Black", "White", "Yellow", "Orange", "Red", "Purple", "Magenta", "Green", "Teal", "Blue"
        )
    }
}