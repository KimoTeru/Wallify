package org.kimoteru.wallify.feature.root.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithText
import androidx.paging.PagingData
import kotlin.test.Test
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.model.topic.Topic
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.core.presentation.photo.AvatarUi
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.feature.photo.presentation.components.PhotoComponent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoUi
import org.kimoteru.wallify.feature.random.presentation.components.RandomComponent
import org.kimoteru.wallify.feature.random.presentation.ui.RandomContract
import org.kimoteru.wallify.feature.random.presentation.ui.RandomUi
import org.kimoteru.wallify.feature.topics.presentation.components.TopicsComponent
import org.kimoteru.wallify.feature.topics.presentation.ui.TopicsContract
import org.kimoteru.wallify.feature.topics.presentation.ui.TopicsUi

/** The curated topics, the random photos and the screen of one photo. */
@OptIn(ExperimentalTestApi::class)
class BrowseScreensTest {

    private val events = RecordedEvents()

    @Test
    fun topicAndItsPhotoArePressed() = screenTest(screen = { Topics() }) {
        events.assertNext(TopicsContract.UiEvent.FirstTopicShown("nature"))
        control("Travel").assertIsSelected()

        press("Nature")
        events.assertNext(TopicsContract.UiEvent.SelectTopic("nature"))

        press("Kim")
        events.assertNext(TopicsContract.UiEvent.OpenPhoto("p1"))
    }

    @Test
    fun topicsKeepTheirChipsInAShortWindow() = screenTest(window = TestWindow.Short, screen = { Topics() }) {
        events.assertNext(TopicsContract.UiEvent.FirstTopicShown("nature"))

        press("Nature")

        events.assertNext(TopicsContract.UiEvent.SelectTopic("nature"))
    }

    @Test
    fun failedTopicsOfferARepeat() = screenTest(screen = { Topics(topics = failed()) }) {
        onNodeWithText("Server error").assertIsDisplayed()
        control("Try again").assertIsDisplayed()
    }

    @Test
    fun randomPhotosAreShuffledAndOpened() = screenTest(
        screen = { Random(RandomContract.UiState(photos = listOf(card("p1", "Kim")))) }
    ) {
        press("Refresh")
        events.assertNext(RandomContract.UiEvent.Shuffle)

        press("Kim")
        events.assertNext(RandomContract.UiEvent.OpenPhoto("p1"))
    }

    @Test
    fun shuffleWaitsForTheRunningOne() = screenTest(
        screen = { Random(RandomContract.UiState(photos = listOf(card("p1", "Kim")), isLoading = true)) }
    ) {
        control("Refresh").assertIsNotEnabled()

        press("Refresh")

        events.assertNext()
    }

    @Test
    fun failedRandomPhotosOfferARepeat() = screenTest(
        screen = { Random(RandomContract.UiState(error = ServerError)) }
    ) {
        press("Try again")

        events.assertNext(RandomContract.UiEvent.Shuffle)
    }

    @Test
    fun everyControlOfAPhotoWorksOnAPhone() = screenTest(height = 1600f, screen = { Photo(PhotoState) }) {
        pressEveryControlOfThePhoto()
    }

    @Test
    fun everyControlOfAPhotoWorksOnAWideWindow() = screenTest(
        window = TestWindow.Desktop,
        height = 1400f,
        screen = { Photo(PhotoState) }
    ) {
        pressEveryControlOfThePhoto()
    }

    @Test
    fun runningActionsOfAPhotoIgnorePresses() = screenTest(
        height = 1600f,
        screen = { Photo(PhotoState.copy(isDownloading = true, pendingCollectionIds = setOf(2))) }
    ) {
        press("Download")
        press("Sky")

        events.assertNext()
    }

    @Test
    fun failedPhotoIsRepeatedAndLeft() = screenTest(
        screen = { Photo(PhotoContract.UiState(isLoading = false, error = ServerError)) }
    ) {
        press("Try again")
        events.assertNext(PhotoContract.UiEvent.Retry)

        press("Back")
        events.assertNext(BaseContract.UiEvent.NavigateBack)
    }

    private fun SkikoComposeUiTest.pressEveryControlOfThePhoto() {
        control("Sea").assertIsSelected()

        press("Photo by Jane Example on Unsplash")
        press("Download")
        press("Open on Unsplash")
        press("Sea")
        press("Sky")
        press("Back")

        events.assertNext(
            PhotoContract.UiEvent.OpenAuthor,
            PhotoContract.UiEvent.Download,
            PhotoContract.UiEvent.OpenSource,
            PhotoContract.UiEvent.ToggleCollection(1),
            PhotoContract.UiEvent.ToggleCollection(2),
            BaseContract.UiEvent.NavigateBack
        )
    }

    @Composable
    private fun Topics(topics: Flow<PagingData<Topic>> = loaded(topic("nature", "Nature"), topic("travel", "Travel"))) {
        TopicsUi(
            component = object : TopicsComponent {
                override val topics = topics
                override val photos: Flow<PagingData<PhotoCardUi>> = loaded(card("p1", "Kim"))

                @Composable
                override fun getUiState() = TopicsContract.UiState(selectedSlug = "travel")

                override fun obtainUiEvent(event: TopicsContract.UiEvent) {
                    // The lists report their state by themselves, nobody pressed that.
                    if (event !is TopicsContract.UiEvent.ListRefreshError) events.add(event)
                }
            }
        )
    }

    @Composable
    private fun Random(state: RandomContract.UiState) {
        RandomUi(
            component = object : RandomComponent {
                @Composable
                override fun getUiState() = state

                override fun obtainUiEvent(event: RandomContract.UiEvent) = events.add(event)
            }
        )
    }

    @Composable
    private fun Photo(state: PhotoContract.UiState) {
        PhotoUi(
            component = object : PhotoComponent {
                @Composable
                override fun getUiState() = state

                override fun obtainUiEvent(event: PhotoContract.UiEvent) = events.add(event)

                override fun obtainBaseEvent(baseEvent: BaseContract.UiEvent) = events.add(baseEvent)
            }
        )
    }

    private fun topic(slug: String, title: String) = Topic(
        id = slug,
        slug = slug,
        title = title,
        description = null,
        totalPhotos = 1,
        coverPhoto = null,
        isIllustration = false
    )

    private companion object {
        val PhotoState = PhotoContract.UiState(
            photo = photo(),
            image = PhotoContract.PhotoImageUi(
                lowUrl = "",
                highUrl = "",
                placeholderKey = "",
                colorArgb = 0xFF336699L,
                aspectRatio = 1.5f
            ),
            author = AvatarUi(name = "Jane Example", initials = "J", imageUrl = null),
            collections = listOf(collection(1, "Sea"), collection(2, "Sky")),
            memberCollectionIds = setOf(1),
            isLoading = false
        )
    }
}