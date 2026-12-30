package org.kimoteru.wallify.feature.root.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.paging.PagingData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.download.DownloadStatus
import org.kimoteru.wallify.core.model.download.PhotoDownload
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.topic.Topic
import org.kimoteru.wallify.core.model.wallpaper.LockScreenWallpaper
import org.kimoteru.wallify.core.model.wallpaper.WallpaperScreen
import org.kimoteru.wallify.core.model.wallpaper.WallpaperStage
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.core.presentation.photo.AvatarUi
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.testing.data.SampleData
import org.kimoteru.wallify.feature.photo.presentation.components.PhotoComponent
import org.kimoteru.wallify.feature.photo.presentation.components.PhotoEditContract
import org.kimoteru.wallify.feature.photo.presentation.components.PhotoEditContract.UiEvent as FormEvent
import org.kimoteru.wallify.feature.photo.presentation.components.WallpaperSetupContract.UiEvent as SetupEvent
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

    /** The filters are in the bar, so they are there while the set loads and when it has failed. */
    @Test
    fun filtersOfRandomPhotosDoNotWaitForThem() = listOf(
        RandomContract.UiState(isLoading = true),
        RandomContract.UiState(error = ServerError)
    ).forEach { state ->
        screenTest(screen = { Random(state) }) {
            press("Portrait")
            events.assertNext(RandomContract.UiEvent.ToggleOrientation(PhotoOrientation.Portrait))
        }
    }

    /** The main action of a list is under the thumb and stays there, however far the list has gone. */
    @Test
    fun mainActionStaysAtTheBottom() = mapOf<String, @Composable () -> Unit>(
        "Refresh" to { SampleScreens.Random(List(40) { index -> card("p$index", "Kim") }) },
        "New collection" to {
            SampleScreens.Collections(cards = List(40) { index -> collectionCard("c$index", "Sky") })
        }
    ).forEach { (name, screen) ->
        screenTest(screen = screen) {
            fun isAtTheBottom() = control(name).fetchSemanticsNode().boundsInRoot.run {
                top > TestWindow.Phone.height / 2 && left > TestWindow.Phone.width / 2
            }
            assertTrue(isAtTheBottom(), name)

            repeat(3) { onRoot().performTouchInput { swipeUp() } }
            waitForIdle()

            control(name).assertIsDisplayed()
            assertTrue(isAtTheBottom(), name)
        }
    }

    @Test
    fun setPulledDownFarEnoughIsShuffled() = screenTest(
        screen = { Random(RandomContract.UiState(photos = listOf(card("p1", "Kim")))) }
    ) {
        onRoot().performTouchInput { swipeDown(startY = centerY, endY = centerY + 40f) }
        waitForIdle()
        events.assertNext()

        onRoot().performTouchInput { swipeDown(startY = centerY, endY = centerY + 400f) }
        waitForIdle()
        events.assertNext(RandomContract.UiEvent.Shuffle)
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
    fun firstSetIsWaitedForWithoutAMessage() = screenTest(
        screen = { Random(RandomContract.UiState(isLoading = true)) }
    ) {
        onNodeWithText("Try again").assertDoesNotExist()
        control("Refresh").assertIsNotEnabled()
    }

    @Test
    fun wallpaperOfAComputerIsTriedOnItsWideScreen() = screenTest(
        window = TestWindow.Desktop,
        screen = {
            val state = wallpaperState(LockScreenWallpaper.SameAsHome)
            Photo(state.copy(wallpaper = state.wallpaper?.copy(screenRatio = 1.6f)))
        }
    ) {
        press("Set")

        val event = assertIs<PhotoContract.UiEvent.SetWallpaper>(events.takeNext().first())
        assertEquals(1.6f, event.placement.screenRatio)
    }

    @Test
    fun failedRandomPhotosOfferARepeat() = screenTest(
        screen = { Random(RandomContract.UiState(error = ServerError)) }
    ) {
        press("Try again")

        events.assertNext(RandomContract.UiEvent.Shuffle)
    }

    @Test
    fun everyControlOfAPhotoWorksOnAPhone() = screenTest(height = SHEET_IN_VIEW, screen = { Photo(PhotoState) }) {
        pressEveryControlOfThePhoto()
    }

    @Test
    fun everyControlOfAPhotoWorksOnAWideWindow() = screenTest(
        window = TestWindow.Desktop,
        height = 1250f,
        screen = { Photo(PhotoState) }
    ) {
        pressEveryControlOfThePhoto()
    }

    @Test
    fun everythingKnownAboutAPhotoIsShown() = screenTest(
        window = TestWindow.Desktop,
        screen = {
            Photo(PhotoState.copy(photo = SampleData.photos.first(), originalSizeBytes = 4_644_244L))
        }
    ) {
        listOf(
            "A lake before the rain",
            "gray clouds over calm water",
            "Oslo, Norway",
            "59.9139, 10.7522",
            "May 3, 2024",
            "May 4, 2024",
            "July 10, 2024",
            "Unsplash License",
            "6000 × 4000 px",
            "24.0 MP",
            "3:2",
            "Landscape",
            "4.6 MB",
            "#26404D",
            "12.3k",
            "Sample One"
        ).forEach { fact -> onNodeWithText(fact).performScrollTo().assertIsDisplayed() }
    }

    @Test
    fun photoIsEnlargedWithTheButtonsAndTheWheel() = screenTest(
        window = TestWindow.Desktop,
        screen = { Photo(PhotoState) }
    ) {
        press("Zoom in")
        control("150%").assertIsDisplayed()

        press("Zoom out")
        control("100%").assertIsDisplayed()

        onRoot().performMouseInput {
            moveTo(Offset(300f, 450f))
            scroll(-3f)
        }
        waitForIdle()
        onNodeWithText("100%").assertDoesNotExist()
    }

    @Test
    fun photoIsEnlargedWithTwoFingersAndTheSheetStillScrolls() = screenTest(screen = { Photo(PhotoState) }) {
        val before = onNodeWithText("About the photo").getUnclippedBoundsInRoot().top

        onRoot().performTouchInput {
            pinch(
                start0 = Offset(180f, 300f),
                end0 = Offset(60f, 300f),
                start1 = Offset(220f, 300f),
                end1 = Offset(340f, 300f)
            )
        }
        // The enlarged photo takes the drag; the sheet moves only by its own part.
        onRoot().performTouchInput { swipeUp(startY = 500f, endY = 200f) }
        waitForIdle()
        assertEquals(before, onNodeWithText("About the photo").getUnclippedBoundsInRoot().top)

        onRoot().performTouchInput { swipeUp(startY = 850f, endY = 500f) }
        waitForIdle()
        assertTrue(onNodeWithText("About the photo").getUnclippedBoundsInRoot().top < before)
    }

    @Test
    fun runningActionsOfAPhotoIgnorePresses() = screenTest(
        height = SHEET_IN_VIEW,
        screen = { Photo(PhotoState.copy(pendingCollectionIds = setOf("2"))) }
    ) {
        scrollAndPress("Sky")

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

    @Test
    fun wallpaperIsPutOnTheChosenScreens() = screenTest(
        screen = { Photo(wallpaperState(LockScreenWallpaper.Own)) }
    ) {
        control("Both").assertIsSelected()
        press("Lock screen")

        events.assertNext(wallpaperEvent(SetupEvent.UpdateTarget(PhotoContract.WallpaperTargetUi.Lock)))
    }

    /** The photo is three times wider than the screen. It is dragged to its left edge and stops there. */
    @Test
    fun wallpaperIsThePartTheUserHasDraggedIntoTheFrame() = screenTest(
        screen = { Photo(wallpaperState(LockScreenWallpaper.Own)) }
    ) {
        dragPhotoToItsLeftEdge()
        press("Set")
        assertCropOfTheWallpaper(left = 0f, right = 1 / 3f)
    }

    /** A screen that has gone out is not composed, and comes back with the next choice. */
    @Test
    fun screensOfTheWallpaperMayBeChangedAgainAndAgain() = screenTest(
        screen = {
            var target by remember { mutableStateOf(PhotoContract.WallpaperTargetUi.Both) }
            val state = wallpaperState(LockScreenWallpaper.Own)
            Photo(state.copy(wallpaper = state.wallpaper?.copy(target = target))) { event ->
                val setup = (event as? PhotoContract.UiEvent.Wallpaper)?.event
                if (setup is SetupEvent.UpdateTarget) target = setup.target
            }
        }
    ) {
        listOf("Home screen", "Lock screen", "Both", "Lock screen", "Home screen", "Both").forEach { target ->
            press(target)
            control(target).assertIsSelected()
        }
    }

    /** Only the lock screen, the left one, is dragged: the other keeps the middle of the photo. */
    @Test
    fun eachScreenHasItsOwnFrameWhenTheUserWantsSo() = screenTest(
        screen = {
            var isSame by remember { mutableStateOf(true) }
            val state = wallpaperState(LockScreenWallpaper.Own)
            Photo(state.copy(wallpaper = state.wallpaper?.copy(hasSameFrame = isSame))) { event ->
                val setup = (event as? PhotoContract.UiEvent.Wallpaper)?.event
                if (setup is SetupEvent.UpdateIsSameFrame) isSame = setup.isSame
            }
        }
    ) {
        press("Same framing for both")
        events.assertNext(wallpaperEvent(SetupEvent.UpdateIsSameFrame(isSame = false)))

        dragPhotoToItsLeftEdge()
        press("Set")
        assertCropOfTheWallpaper(left = 0f, right = 1 / 3f, homeLeft = 1 / 3f, homeRight = 2 / 3f)
    }

    private fun wallpaperEvent(event: SetupEvent) = PhotoContract.UiEvent.Wallpaper(event)

    private fun SkikoComposeUiTest.dragPhotoToItsLeftEdge() = repeat(DRAGS_TO_THE_EDGE) {
        onRoot().performTouchInput { swipe(start = Offset(40f, 330f), end = Offset(180f, 330f)) }
        waitForIdle()
    }

    private fun assertCropOfTheWallpaper(
        left: Float,
        right: Float,
        homeLeft: Float = left,
        homeRight: Float = right
    ) {
        val (set, hide) = events.takeNext()
        val crops = assertIs<PhotoContract.UiEvent.SetWallpaper>(set).placement.crops
        val lock = crops.getValue(WallpaperScreen.Lock)
        val home = crops.getValue(WallpaperScreen.Home)

        assertEquals<Any>(wallpaperEvent(SetupEvent.Hide), hide)
        listOf(left to lock.left, right to lock.right, homeLeft to home.left, homeRight to home.right)
            .forEach { (expected, actual) -> assertEquals(expected, actual, absoluteTolerance = 0.01f) }
    }

    /** The form of an own photo: every field is named, and the text goes to its own one. */
    @Test
    fun ownPhotoIsEdited() = screenTest(
        height = 1400f,
        screen = {
            var form by remember { mutableStateOf(PhotoContract.EditForm.of(photo())) }
            Photo(PhotoState.copy(edit = PhotoEditContract.UiState(form = form))) { event ->
                val typed = (event as? PhotoContract.UiEvent.Edit)?.event
                if (typed is FormEvent.UpdateField) form = form.with(typed.field, typed.value)
            }
        }
    ) {
        PhotoContract.EditField.entries.forEachIndexed { index, field ->
            onAllNodes(hasSetTextAction())[index].performTextReplacement("$index")
            waitForIdle()
            events.assertNext(PhotoContract.UiEvent.Edit(FormEvent.UpdateField(field, "$index")))
        }
        listOf("Camera brand", "Camera model").forEach { onNodeWithText(it).assertIsDisplayed() }

        press("Save")
        events.assertNext(PhotoContract.UiEvent.SaveEdit)

        press("Close")
        events.assertNext(PhotoContract.UiEvent.Edit(FormEvent.Hide))
    }

    @Test
    fun userWithoutCollectionsIsToldSo() = screenTest(
        height = SHEET_IN_VIEW,
        screen = { Photo(PhotoState, collections = loaded()) }
    ) {
        onNodeWithText("You have no collections yet.").performScrollTo().assertIsDisplayed()
    }

    /** A wallpaper is downloaded first: only its own button shows that, or one press starts two animations. */
    @Test
    fun downloadOfAWallpaperIsShownOnce() = screenTest(
        window = TestWindow.Desktop,
        screen = {
            Photo(
                PhotoState.copy(
                    download = PhotoDownload(
                        id = "d1",
                        photoId = "p1",
                        author = "Jane Example",
                        previewUrl = "",
                        quality = ImageQuality.Original,
                        status = DownloadStatus.Running,
                        receivedBytes = 1,
                        totalBytes = 2
                    ),
                    wallpaperStage = WallpaperStage.Downloading(0.5f)
                )
            )
        }
    ) {
        onAllNodes(hasText("Downloading 50%") or hasContentDescription("Downloading 50%")).assertCountEquals(1)
        control("Download").assertIsDisplayed()
    }

    /** A wide photo stands apart from the edge of the window the way it stands apart from the panel. */
    @Test
    fun photoBesideThePanelDoesNotTouchTheWindow() = screenTest(
        window = TestWindow.Desktop,
        screen = { Photo(PhotoState) }
    ) {
        val pixels = onRoot().captureToImage().toPixelMap()
        val middle = pixels.height / 2
        val photo = pixels[pixels.width / 4, middle]

        assertNotEquals(photo, pixels[8, middle])
        assertEquals(photo, pixels[24, middle])
    }

    /** There is nothing to choose on a computer. */
    @Test
    fun lockScreenOfAComputerIsLeftToItsSettings() = screenTest(
        window = TestWindow.Desktop,
        screen = { Photo(wallpaperState(LockScreenWallpaper.InSettings)) }
    ) {
        onAllNodes(hasText("Both")).assertCountEquals(0)
        press("Lock screen settings")

        events.assertNext(PhotoContract.UiEvent.OpenLockScreenSettings)
    }

    private fun wallpaperState(lockScreen: LockScreenWallpaper) = PhotoState.copy(
        wallpaper = PhotoContract.WallpaperUi(lockScreen = lockScreen, screenRatio = 0.5f, time = SampleTime)
    )

    private fun SkikoComposeUiTest.pressEveryControlOfThePhoto() {
        control("Sea").assertIsSelected()

        press("Photo by Jane Example on Unsplash")
        press("Download")
        press("Set as wallpaper")
        press("Open on Unsplash")
        press("Share the photo")
        scrollAndPress("lake")
        scrollAndPress("Sea")
        scrollAndPress("Sky")
        press("Back")

        events.assertNext(
            PhotoContract.UiEvent.OpenAuthor,
            PhotoContract.UiEvent.Download,
            PhotoContract.UiEvent.ShowWallpaper,
            PhotoContract.UiEvent.OpenSource,
            PhotoContract.UiEvent.Share,
            PhotoContract.UiEvent.OpenTag("lake"),
            PhotoContract.UiEvent.ToggleCollection("1"),
            PhotoContract.UiEvent.ToggleCollection("2"),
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
    private fun Photo(
        state: PhotoContract.UiState,
        collections: Flow<PagingData<PhotoCollection>> = loaded(collection("1", "Sea"), collection("2", "Sky")),
        onEvent: (PhotoContract.UiEvent) -> Unit = {}
    ) {
        val shown = collections

        PhotoUi(
            component = object : PhotoComponent {
                override val collections = shown

                @Composable
                override fun getUiState() = state

                override fun obtainUiEvent(event: PhotoContract.UiEvent) {
                    events.add(event)
                    onEvent(event)
                }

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
        const val DRAGS_TO_THE_EDGE = 8

        /** The sheet of a photo starts low in the window: in such a high one all of it is seen without a scroll. */
        const val SHEET_IN_VIEW = 4000f

        val PhotoState = PhotoContract.UiState(
            photo = photo(),
            image = PhotoContract.PhotoImageUi(
                photoId = "p1",
                lowUrl = "",
                highUrl = "",
                fullUrl = "",
                placeholderKey = "",
                colorArgb = 0xFF336699L,
                aspectRatio = 1.5f
            ),
            author = AvatarUi(name = "Jane Example", initials = "J", imageUrl = null),
            memberCollectionIds = setOf("1"),
            isLoading = false
        )
    }
}