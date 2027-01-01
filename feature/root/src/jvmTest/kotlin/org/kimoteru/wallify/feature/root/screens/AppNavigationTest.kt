package org.kimoteru.wallify.feature.root.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.width
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.kimoteru.wallify.core.domain.repository.WallpaperResult
import org.kimoteru.wallify.core.model.download.DownloadStatus
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.settings.ThemeMode
import org.kimoteru.wallify.core.model.wallpaper.WallpaperStage
import org.kimoteru.wallify.core.presentation.commands.AppCommand
import org.kimoteru.wallify.core.presentation.commands.CommandMenu
import org.kimoteru.wallify.core.testing.data.SampleData
import org.kimoteru.wallify.core.testing.data.photo
import org.kimoteru.wallify.core.testing.data.user

@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class AppNavigationTest : AppTest() {

    @Test
    fun splashOpensTheFeedOfASignedInUser() = appTest {
        waitForControl(FEED_PHOTO)

        control("All photos").assertIsSelected()
    }

    @Test
    fun splashOpensTheSignInWithoutASessionAndTheScreenFollowsIt() {
        authRepository.session.tryEmit(false)

        appTest {
            waitForControl("Sign in with Unsplash")

            tap("Sign in with Unsplash")
            waitForControl(FEED_PHOTO)

            authRepository.session.tryEmit(false)
            waitForControl("Sign in with Unsplash")
        }
    }

    @Test
    fun everyTabOpensAndBackLeadsToTheFeed() = appTest {
        waitForControl(FEED_PHOTO)

        listOf("Curated", "Collections", "Random", "Studio", "Settings").forEach { tab ->
            tap(tab)
            control(tab).assertIsSelected()

            assertTrue(goBack())
            control("All photos").assertIsSelected()
        }
    }

    @Test
    fun photoIsActedOnWithTheKeys() = appTest(TestWindow.Desktop) {
        waitForControl(FEED_PHOTO)
        tap(FEED_PHOTO)
        waitForControl("Set as wallpaper")

        listOf(AppCommand.Download, AppCommand.Share, AppCommand.OpenSource).forEach { run(it) }

        assertEquals(1, downloadRepository.downloads.value.size)
        assertEquals(1, shareManager.sharedUrls.value.size)
        assertEquals(1, intentNavigator.openedUrls.size)
    }

    @Test
    fun commandsOfAPhotoLiveAsLongAsItsScreen() = appTest(TestWindow.Desktop) {
        waitForControl(FEED_PHOTO)
        val ofPhoto = listOf(AppCommand.Download, AppCommand.SetWallpaper, AppCommand.Share, AppCommand.ZoomIn)
        assertTrue(ofPhoto.none(commands::isAvailable))
        assertFalse(commands.isAvailable(AppCommand.Back))

        tap(FEED_PHOTO)
        waitForControl("Set as wallpaper")
        assertTrue(ofPhoto.all(commands::isAvailable))

        run(AppCommand.ZoomIn)
        control("150%").assertIsDisplayed()

        run(AppCommand.SetWallpaper)
        tap("Set")
        assertEquals(1, wallpaperRepository.requested.size)

        run(AppCommand.Back)
        waitForControl("Menu")
        assertTrue(ofPhoto.none(commands::isAvailable))
    }

    @Test
    fun photoIsDownloadedByTheAppFromTheButtonToTheFile() = appTest(TestWindow.Desktop) {
        waitForControl(FEED_PHOTO)
        tap(FEED_PHOTO)
        waitForControl("Download")

        tap("Download")
        waitForControl("Downloading 0%")
        val id = downloadRepository.downloads.value.single().id
        downloadRepository.change(id) {
            copy(status = DownloadStatus.Running, receivedBytes = 2_000_000, totalBytes = 4_000_000)
        }
        waitForControl("Downloading 50%")

        tap("Downloading 50%")
        waitForControl("Cancel the download")
        onNodeWithText("Original • 2.0 of 4.0 MB").assertIsDisplayed()

        downloadRepository.change(id) { copy(status = DownloadStatus.Done, receivedBytes = 4_000_000) }
        waitForControl("Show in folder")
        tap("Show in folder")
        assertEquals(listOf(id), downloadRepository.revealed)

        tap("Clear the list")
        settle()
        onNodeWithText("Nothing downloaded yet").assertIsDisplayed()

        tap("Back")
        waitForControl("Download")
    }

    @Test
    fun wallpaperIsSeenFromThePressToTheNoticeOnAnotherScreen() = appTest(TestWindow.Desktop) {
        waitForControl(FEED_PHOTO)
        tap(FEED_PHOTO)
        waitForControl("Set as wallpaper")

        tap("Set as wallpaper")
        tap("Set")
        waitForControl("Getting the photo…")
        val change = assertNotNull(wallpaperRepository.change.value)

        listOf(
            WallpaperStage.Downloading(0.45f) to "Downloading 45%",
            WallpaperStage.Applying to "Setting the wallpaper…",
            WallpaperStage.Done to "Wallpaper is set"
        ).forEach { (stage, label) ->
            wallpaperRepository.change.value = change.copy(stage = stage)
            waitForControl(label)
        }

        assertTrue(goBack())
        waitForControl("Menu")
        wallpaperRepository.results.tryEmit(WallpaperResult.Changed(change.photo))
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) {
            queue.scheduler.runCurrent()
            onAllNodes(hasText("The wallpaper has changed")).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun downloadsOpenFromTheSettingsAndByTheCommand() = appTest {
        waitForControl(FEED_PHOTO)

        run(AppCommand.Downloads)
        onNodeWithText("Nothing downloaded yet").assertIsDisplayed()
        assertTrue(goBack())

        tap("Settings")
        onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Open downloads"))
        press("Open downloads")
        settle()
        onNodeWithText("Nothing downloaded yet").assertIsDisplayed()
    }

    @Test
    fun commandOpensATab() = appTest {
        waitForControl(FEED_PHOTO)

        run(AppCommand.Collections)

        control("Collections").assertIsSelected()
    }

    @Test
    fun commandsOfTheTabsAreNotAvailableOverAPhotoAndReturnAfterIt() = appTest {
        val ofTabs = listOf(AppCommand.Feed, AppCommand.Collections, AppCommand.Settings, AppCommand.Downloads)
        waitForControl(FEED_PHOTO)

        tap(FEED_PHOTO)
        waitForControl("Download")
        assertTrue(ofTabs.none(commands::isAvailable))

        run(AppCommand.Back)
        waitForControl(FEED_PHOTO)
        assertTrue(ofTabs.all(commands::isAvailable))
    }

    @Test
    fun searchCommandFocusesTheFieldFromAnotherTab() = appTest {
        waitForControl(FEED_PHOTO)
        tap("Settings")

        run(AppCommand.Search)
        waitForControl(FEED_PHOTO)

        onNode(hasSetTextAction()).assertIsFocused()
    }

    /** Windows has no menu bar: the same commands are in a panel over the window. */
    @Test
    fun menuPanelRunsTheCommandsOfTheScreenAndCloses() {
        var isOpen by mutableStateOf(false)

        appTest(
            window = TestWindow.Desktop,
            overlay = {
                if (isOpen) {
                    CommandMenu(commands = commands, contentPadding = PaddingValues(), onDismiss = { isOpen = false })
                }
            }
        ) {
            waitForControl(FEED_PHOTO)

            isOpen = true
            settle()
            scrollAndPress("Collections")
            settle()
            assertFalse(isOpen)
            waitForControl("Menu")

            isOpen = true
            settle()
            control("Back").assertIsNotEnabled()

            onRoot().performKeyInput { pressKey(Key.Escape) }
            settle()
            assertFalse(isOpen)
        }
    }

    @Test
    fun nothingToOpenBeforeTheSignIn() {
        authRepository.session.tryEmit(false)

        appTest {
            waitForControl("Sign in with Unsplash")

            assertTrue(AppCommand.entries.none(commands::isAvailable))
        }
    }

    @Test
    fun openedTabPressedAgainStaysOpen() = appTest {
        waitForControl(FEED_PHOTO)
        tap("Curated")

        tap("Curated")

        control("Curated").assertIsSelected()
    }

    @Test
    fun backFromTheFeedIsLeftToThePlatform() = appTest {
        waitForControl(FEED_PHOTO)

        assertFalse(goBack())
    }

    @Test
    fun photoAndItsAuthorOpenOverTheTabsAndCloseOneByOne() = appTest {
        waitForControl(FEED_PHOTO)

        tap(FEED_PHOTO)
        waitForControl("Photo by Jane Example on Unsplash")

        tap("Photo by Jane Example on Unsplash")
        waitForControl("Upload photo")

        tap("Back")
        waitForControl("Photo by Jane Example on Unsplash")

        assertTrue(goBack())
        waitForControl("All photos")
        control("All photos").assertIsSelected()
    }

    @Test
    fun tagOfAPhotoOpensItsSearchAndBackReturnsToThePhoto() = appTest(height = 4000f) {
        waitForControl(FEED_PHOTO)
        tap(FEED_PHOTO)
        waitForControl("lake")

        scrollAndPress("lake")
        waitForControl("Authors")
        control("Photos").assertIsSelected()

        tap("Back")
        waitForControl("Photo by Jane Example on Unsplash")
    }

    @Test
    fun authorFoundByTheSearchOpens() = appTest {
        waitForControl(FEED_PHOTO)

        control("Search photos").performTextInput("kim")
        control("kim").performImeAction()
        waitForControl("Authors")
        tap("Authors")
        waitForControl("Kim Sample")
        tap("Kim Sample")
        waitForControl("Back")

        onNodeWithText("@kim").assertIsDisplayed()
        onNodeWithText("Upload photo").assertDoesNotExist()
    }

    @Test
    fun collectionOverTheFeedOpensAndCloses() = appTest(TestWindow.Desktop) {
        waitForControl("Sea")

        tap("Sea")
        waitForControl("Similar")

        assertTrue(goBack())
        waitForControl(FEED_PHOTO)
    }

    @Test
    fun authorPhotoAndSimilarOnesOpenFromACollection() = appTest(TestWindow.Desktop) {
        waitForControl("Sea")
        tap("Sea")
        waitForControl("Similar")

        // The author stands above the photos.
        tap("Jane Example")
        waitForControl("Upload photo")
        assertTrue(goBack())
        waitForControl("Similar")

        press("Jane Example", index = 1)
        waitForControl("Set as wallpaper")
        assertTrue(goBack())
        waitForControl("Similar")

        tap("Similar")
        waitForControl("City")
        tap("City")
        waitForControl("Kim Sample")
    }

    @Test
    fun photosOpenFromEveryTabAndFromTheDownloads() = appTest {
        waitForControl(FEED_PHOTO)

        listOf("Curated", "Random").forEach { tab ->
            tap(tab)
            waitForControl(FEED_PHOTO)
            tap(FEED_PHOTO)
            waitForControl("Set as wallpaper")
            assertTrue(goBack())
        }

        downloadRepository.start(SampleData.photos.first(), ImageQuality.High)
        run(AppCommand.Downloads)
        waitForControl("Open the photo")
        tap("Open the photo")
        waitForControl("Set as wallpaper")
    }

    @Test
    fun photoAndCollectionOpenFromAProfile() = appTest(height = 2000f) {
        waitForControl(FEED_PHOTO)
        tap("Studio")
        waitForControl("Photo")

        tap("Photo")
        waitForControl("Set as wallpaper")
        assertTrue(goBack())
        waitForControl("Upload photo")

        press("Collections", index = 1)
        waitForControl("Drafts")
        tap("Drafts")
        waitForControl("Similar")
    }

    @Test
    fun topicOverTheFeedOpensChosenOnItsTab() = appTest(TestWindow.Desktop) {
        waitForControl("Travel")

        tap("Travel")
        waitForControl("Travel")

        control("Travel").assertIsSelected()
        tap("Menu")
        control("Curated").assertIsSelected()
    }

    @Test
    fun actionOfAWideWindowIsInLineWithTheMenuButton() = appTest(TestWindow.Desktop) {
        waitForControl(FEED_PHOTO)
        val menu = control("Menu").getUnclippedBoundsInRoot()

        tap("Menu")
        tap("Collections")
        waitForControl("New collection")

        assertEquals(menu.bottom, control("New collection").getUnclippedBoundsInRoot().bottom)
    }

    @Test
    fun actionOfAPhoneIsOverTheDock() = appTest {
        waitForControl(FEED_PHOTO)
        tap("Collections")
        waitForControl("New collection")

        val dock = control("Settings").getUnclippedBoundsInRoot()
        assertTrue(control("New collection").getUnclippedBoundsInRoot().bottom < dock.top)
    }

    @Test
    fun menuOfAWideWindowFoldsAndLetsThePressThrough() = appTest(TestWindow.Desktop) {
        waitForControl(FEED_PHOTO)
        onAllNodes(hasText("Settings")).assertCountEquals(0)

        tap("Menu")
        control("Settings").assertIsDisplayed()

        // The photo pressed beside the open menu opens at once, the menu does not eat the press.
        tap(FEED_PHOTO)
        waitForControl("Download")

        assertTrue(goBack())
        waitForControl("Menu")
        onAllNodes(hasText("Settings")).assertCountEquals(0)
    }

    @Test
    fun menuOpensUnderTheMouseAndFoldsWhenItLeaves() = appTest(TestWindow.Desktop) {
        waitForControl(FEED_PHOTO)

        control("Menu").performMouseInput { moveTo(center) }
        settle()
        control("Settings").assertIsDisplayed()

        // The mouse goes over the rows, and the menu stays.
        control("Random").performMouseInput { moveTo(center) }
        mainClock.advanceTimeBy(FOLD_WAIT_MILLIS)
        settle()
        control("Settings").assertIsDisplayed()

        onRoot().performMouseInput { moveTo(center) }
        mainClock.advanceTimeBy(FOLD_WAIT_MILLIS)
        settle()
        onAllNodes(hasText("Settings")).assertCountEquals(0)
    }

    @Test
    fun everyWindowHasTheTabs() {
        TestWindow.entries.forEach { window ->
            stopKoinAfterTest()
            startKoinWithFakes()

            appTest(window) {
                waitForControl(FEED_PHOTO)
                if (window != TestWindow.Phone) tap("Menu")
                tap("Settings")

                // The mouse is still over the menu, so a chosen tab leaves it open.
                control("Settings").assertIsSelected()
            }
        }
    }

    @Test
    fun feedStaysWhereItWasLeftWhenAPhotoCloses() {
        feedPhotos = List(FEED_SIZE) { index ->
            photo(id = "p$index", user = user(id = "u$index", name = "Author $index"))
        }
        stopKoinAfterTest()
        startKoinWithFakes()

        appTest {
            waitForControl("Author 0")
            repeat(3) {
                onRoot().performTouchInput { swipeUp(startY = 700f, endY = 200f, durationMillis = 600) }
                settle()
            }
            val shown = (1 until FEED_SIZE).map { index -> "Author $index" }
                .first { name -> onAllNodes(hasContentDescription(name)).fetchSemanticsNodes().isNotEmpty() }
            val before = control(shown).getUnclippedBoundsInRoot()

            tap(shown)
            waitForControl("Download")
            assertTrue(goBack())
            waitForControl(shown)

            assertEquals(before, control(shown).getUnclippedBoundsInRoot())
        }
    }

    @Test
    fun dockGetsSmallerOnTheWayDownAndGrowsBackOnTheWayUp() = appTest {
        waitForControl(FEED_PHOTO)
        tap("Settings")
        val whole = control("All photos").getUnclippedBoundsInRoot()

        onRoot().performTouchInput { swipeUp(startY = centerY, endY = 0f) }
        settle()
        assertTrue(control("All photos").getUnclippedBoundsInRoot().width < whole.width)

        onRoot().performTouchInput { swipeDown(startY = centerY, endY = bottom) }
        settle()
        assertEquals(whole, control("All photos").getUnclippedBoundsInRoot())
    }

    @Test
    fun chosenThemeIsSaved() = appTest(height = 2800f) {
        waitForControl(FEED_PHOTO)
        tap("Settings")

        tap("Night")

        control("Night").assertIsSelected()
        assertEquals(ThemeMode.Night, settingsRepository.settings.value.themeMode)
    }

    @Test
    fun lostConnectionIsToldUntilItReturns() = appTest {
        waitForControl(FEED_PHOTO)

        connectivityRepository.isOnline.value = false
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) {
            queue.scheduler.runCurrent()
            onAllNodes(hasText(NO_INTERNET)).fetchSemanticsNodes().isNotEmpty()
        }
        onNodeWithText(NO_INTERNET).assertIsDisplayed()

        connectivityRepository.isOnline.value = true
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) {
            queue.scheduler.runCurrent()
            onAllNodes(hasText(NO_INTERNET)).fetchSemanticsNodes().isEmpty()
        }
    }

    private fun SkikoComposeUiTest.run(command: AppCommand) {
        assertTrue(runOnIdle { commands.run(command) })
        settle()
    }

    private companion object {
        const val FEED_SIZE = 60

        /** Longer than the open menu waits for the mouse to come back. */
        const val FOLD_WAIT_MILLIS = 500L
        const val NO_INTERNET = "No internet connection"
    }
}