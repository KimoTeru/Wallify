package org.kimoteru.wallify.feature.root.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.paging.PagingData
import kotlin.test.Test
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.model.photo.ContentFilter
import org.kimoteru.wallify.core.model.photo.PhotoColor
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.SearchOrder
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.feature.feed.presentation.components.FeedComponent
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.SearchFilters
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiEvent
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiState
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedUi

@OptIn(ExperimentalTestApi::class)
class FeedScreenTest {

    private val events = RecordedEvents()

    @Test
    fun photoOpens() = screenTest(screen = { Feed() }) {
        press("Kim")

        events.assertNext(UiEvent.OpenPhoto("p1"))
    }

    @Test
    fun searchIsTypedAndSentWithTheKeyboard() = screenTest(screen = { Feed() }) {
        control("Search photos").performTextInput("s")
        events.assertNext(UiEvent.ChangeQuery("s"))

        control("Search photos").performImeAction()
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
    fun failedListNamesTheErrorAndOffersARepeat() = screenTest(screen = { Feed(photos = failed()) }) {
        onNodeWithText("Server error").assertIsDisplayed()
        control("Try again").assertIsDisplayed()
    }

    @Test
    fun everyFilterSendsItsChoice() = screenTest(
        window = TestWindow.Tablet,
        height = 1200f,
        screen = { Feed(UiState(isFiltersVisible = true)) }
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

    @Test
    fun chosenFiltersAreMarked() = screenTest(
        window = TestWindow.Tablet,
        height = 1200f,
        screen = {
            Feed(
                UiState(
                    isFiltersVisible = true,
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
        screen = { Feed(UiState(isFiltersVisible = true)) }
    ) {
        press("Apply")

        events.assertNext(UiEvent.ApplyFilters, UiEvent.HideFilters)
    }

    @Test
    fun crossClosesTheFilters() = screenTest(screen = { Feed(UiState(isFiltersVisible = true)) }) {
        press("Close")

        events.assertNext(UiEvent.HideFilters)
    }

    @Test
    fun tapOutsideClosesTheFilters() = screenTest(
        window = TestWindow.Tablet,
        screen = { Feed(UiState(isFiltersVisible = true)) }
    ) {
        Thread.sleep(400)
        onRoot().performTouchInput { click(Offset(5f, 5f)) }
        waitForIdle()

        events.assertNext(UiEvent.HideFilters)
    }

    @Test
    fun applyIsReachedInAShortWindowWithALargeFont() = screenTest(
        window = TestWindow.Short,
        fontScale = 2f,
        screen = { Feed(UiState(isFiltersVisible = true)) }
    ) {
        repeat(3) { onRoot().performTouchInput { swipeUp(startY = centerY, endY = 0f) } }
        control("Strict").assertIsDisplayed()

        press("Apply")

        events.assertNext(UiEvent.ApplyFilters, UiEvent.HideFilters)
    }

    @Composable
    private fun Feed(
        state: UiState = UiState(),
        photos: Flow<PagingData<PhotoCardUi>> = loaded(card("p1", "Kim"), card("p2", "Lee"))
    ) {
        FeedUi(
            component = object : FeedComponent {
                override val photos = photos

                @Composable
                override fun getUiState(): UiState = state

                override fun obtainUiEvent(event: UiEvent) {
                    // The list reports its state by itself, nobody pressed that.
                    if (event !is UiEvent.ListRefreshError) events.add(event)
                }
            }
        )
    }
}