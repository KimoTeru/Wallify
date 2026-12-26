package org.kimoteru.wallify.feature.root.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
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
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.backhandler.BackDispatcher
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.domain.repository.AuthRepository
import org.kimoteru.wallify.core.domain.repository.CollectionRepository
import org.kimoteru.wallify.core.domain.repository.ConnectivityRepository
import org.kimoteru.wallify.core.domain.repository.DownloadRepository
import org.kimoteru.wallify.core.domain.repository.PhotoRepository
import org.kimoteru.wallify.core.domain.repository.RequestStatsRepository
import org.kimoteru.wallify.core.domain.repository.SearchRepository
import org.kimoteru.wallify.core.domain.repository.TopicRepository
import org.kimoteru.wallify.core.domain.repository.UserRepository
import org.kimoteru.wallify.core.domain.repository.UserSettingsRepository
import org.kimoteru.wallify.core.domain.repository.WallpaperRepository
import org.kimoteru.wallify.core.domain.repository.WallpaperResult
import org.kimoteru.wallify.core.domain.usecase.settings.ObserveUserSettingsUseCase
import org.kimoteru.wallify.core.domain.usecase.settings.UpdateUserSettingsUseCase
import org.kimoteru.wallify.core.model.download.DownloadStatus
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.settings.AnimationSpeed
import org.kimoteru.wallify.core.model.settings.GraphicsMode
import org.kimoteru.wallify.core.model.settings.ThemeMode
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.model.wallpaper.WallpaperStage
import org.kimoteru.wallify.core.platform.managers.clipboard.ClipboardManager
import org.kimoteru.wallify.core.platform.managers.intent.IntentNavigator
import org.kimoteru.wallify.core.platform.managers.share.ShareManager
import org.kimoteru.wallify.core.platform.managers.system.DeviceTier
import org.kimoteru.wallify.core.platform.managers.system.SystemFeatures
import org.kimoteru.wallify.core.platform.time.DeviceClock
import org.kimoteru.wallify.core.presentation.commands.AppCommand
import org.kimoteru.wallify.core.presentation.commands.AppCommands
import org.kimoteru.wallify.core.presentation.commands.CommandMenu
import org.kimoteru.wallify.core.presentation.commands.LocalAppCommands
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.data.NotifierManagerImpl
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.NotifierManager
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.presentation.ui.NotifierManagerLogic
import org.kimoteru.wallify.core.testing.data.SampleData
import org.kimoteru.wallify.core.testing.data.photo
import org.kimoteru.wallify.core.testing.data.user
import org.kimoteru.wallify.core.testing.fake.FakeAppDispatchers
import org.kimoteru.wallify.core.testing.fake.FakeAuthRepository
import org.kimoteru.wallify.core.testing.fake.FakeClipboardManager
import org.kimoteru.wallify.core.testing.fake.FakeClockFormat
import org.kimoteru.wallify.core.testing.fake.FakeCollectionRepository
import org.kimoteru.wallify.core.testing.fake.FakeConnectivityRepository
import org.kimoteru.wallify.core.testing.fake.FakeDownloadRepository
import org.kimoteru.wallify.core.testing.fake.FakeIntentNavigator
import org.kimoteru.wallify.core.testing.fake.FakePhotoRepository
import org.kimoteru.wallify.core.testing.fake.FakeRequestStatsRepository
import org.kimoteru.wallify.core.testing.fake.FakeSearchRepository
import org.kimoteru.wallify.core.testing.fake.FakeShareManager
import org.kimoteru.wallify.core.testing.fake.FakeSystemFeatures
import org.kimoteru.wallify.core.testing.fake.FakeTimeProvider
import org.kimoteru.wallify.core.testing.fake.FakeTimeZoneProvider
import org.kimoteru.wallify.core.testing.fake.FakeTopicRepository
import org.kimoteru.wallify.core.testing.fake.FakeUserRepository
import org.kimoteru.wallify.core.testing.fake.FakeUserSettingsRepository
import org.kimoteru.wallify.core.testing.fake.FakeWallpaperRepository
import org.kimoteru.wallify.feature.auth.presentation.components.AuthLogic
import org.kimoteru.wallify.feature.collections.presentation.components.CollectionLogic
import org.kimoteru.wallify.feature.collections.presentation.components.CollectionsLogic
import org.kimoteru.wallify.feature.downloads.presentation.components.DownloadsLogic
import org.kimoteru.wallify.feature.feed.presentation.components.FeedLogic
import org.kimoteru.wallify.feature.main.presentation.components.MainGraphLogic
import org.kimoteru.wallify.feature.photo.presentation.components.PhotoLogic
import org.kimoteru.wallify.feature.profile.presentation.components.ProfileLogic
import org.kimoteru.wallify.feature.profile.presentation.components.ProfileTarget
import org.kimoteru.wallify.feature.random.presentation.components.RandomLogic
import org.kimoteru.wallify.feature.root.presentation.components.DefaultRootGraphComponent
import org.kimoteru.wallify.feature.root.presentation.components.RootGraphLogic
import org.kimoteru.wallify.feature.root.presentation.ui.RootGraphUi
import org.kimoteru.wallify.feature.settings.presentation.components.SettingsLogic
import org.kimoteru.wallify.feature.splash.presentation.components.SplashLogic
import org.kimoteru.wallify.feature.topics.presentation.components.TopicsLogic
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

/** The whole app in memory: the real screens, logics and navigation over the photo service of [SampleData]. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class AppNavigationTest {

    private val queue = StandardTestDispatcher()
    private val authRepository = FakeAuthRepository().apply { session.tryEmit(true) }
    private val connectivityRepository = FakeConnectivityRepository()
    private val settingsRepository = FakeUserSettingsRepository()
    private val wallpaperRepository = FakeWallpaperRepository()
    private val downloadRepository = FakeDownloadRepository()
    private val shareManager = FakeShareManager()
    private val intentNavigator = FakeIntentNavigator()
    private val commands = AppCommands(modifierName = "⌘", shiftName = "⇧")
    private val back = BackDispatcher()
    private var feedPhotos = SampleData.photos

    @BeforeTest
    fun startKoinWithFakes() {
        startKoin { modules(repositories, logics) }
    }

    @AfterTest
    fun stopKoinAfterTest() = stopKoin()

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

    /** Nothing of the settings is left on the next tab, whatever was chosen in them a moment ago. */
    @Test
    fun tabAfterTheLightSettingsLooksAsAlways() = tabsAfterTheSettingsLookAsAlways(GraphicsMode.Light)

    @Test
    fun tabAfterTheBalancedSettingsLooksAsAlways() = tabsAfterTheSettingsLookAsAlways(GraphicsMode.Balanced)

    private fun tabsAfterTheSettingsLookAsAlways(graphics: GraphicsMode) {
        settingsRepository.settings.value = UserSettings(graphicsMode = graphics)

        appTest {
            waitForControl(FEED_PHOTO)
            val tabs = listOf("Collections", "Random", "Studio", "Curated")
            // The first visit loads the photos, and the picture is taken on the second one.
            tabs.forEach { tab -> tap(tab) }
            val usual = tabs.associateWith { tab ->
                tap(tab)
                picture()
            }

            AnimationSpeed.entries.forEach { speed ->
                tabs.forEach { tab ->
                    tap("Settings")
                    settingsRepository.settings.value = UserSettings(graphicsMode = graphics, animationSpeed = speed)
                    settle()

                    tap(tab)

                    // The photos come in a moment later; what is left of another screen would stay.
                    waitUntil("$tab looks as usual after $speed", TIMEOUT_MILLIS) {
                        queue.scheduler.runCurrent()
                        usual.getValue(tab).contentEquals(picture())
                    }
                }
            }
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
    fun commandOpensATabOverAnyScreen() = appTest {
        waitForControl(FEED_PHOTO)
        tap(FEED_PHOTO)
        waitForControl("Download")

        run(AppCommand.Collections)
        waitForControl("Collections")

        control("Collections").assertIsSelected()
        assertFalse(commands.isAvailable(AppCommand.Back))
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
            tap(FEED_PHOTO)
            waitForControl("Set as wallpaper")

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
            stopKoin()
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
        stopKoin()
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

    private fun appTest(
        window: TestWindow = TestWindow.Phone,
        height: Float = window.height,
        overlay: @Composable () -> Unit = {},
        block: SkikoComposeUiTest.() -> Unit
    ) {
        val lifecycle = LifecycleRegistry()
        val root = DefaultRootGraphComponent(
            componentContext = DefaultComponentContext(lifecycle = lifecycle, backHandler = back),
            finishApp = {}
        )
        lifecycle.resume()

        screenTest(
            window = window,
            height = height,
            screen = {
                CompositionLocalProvider(LocalAppCommands provides commands) {
                    RootGraphUi(component = root)
                    overlay()
                }
            },
            block = block
        )
    }

    /** What the menu bar and the keys of a computer do. */
    private fun SkikoComposeUiTest.run(command: AppCommand) {
        assertTrue(runOnIdle { commands.run(command) })
        settle()
    }

    private fun SkikoComposeUiTest.waitForControl(name: String) {
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) {
            queue.scheduler.runCurrent()
            onAllNodes(hasClickAction() and (hasText(name) or hasContentDescription(name)))
                .fetchSemanticsNodes().isNotEmpty()
        }
        settle()
    }

    /** Runs what the logics have queued, like the main thread of the app does between frames. */
    private fun SkikoComposeUiTest.settle() {
        repeat(SETTLE_ROUNDS) {
            queue.scheduler.runCurrent()
            waitForIdle()
        }
    }

    private fun SkikoComposeUiTest.picture(): IntArray = onRoot().captureToImage().toPixelMap().buffer

    private fun SkikoComposeUiTest.tap(name: String) {
        press(name)
        settle()
    }

    /** What the back button and the Esc key do; `false` when nobody takes it and the platform closes the app. */
    private fun SkikoComposeUiTest.goBack(): Boolean = back.back().also { settle() }

    private val repositories = module {
        single<AppDispatchers> { FakeAppDispatchers(queue) }
        single<IntentNavigator> { intentNavigator }
        single<WallpaperRepository> { wallpaperRepository }
        single { DeviceClock(FakeTimeProvider(), FakeTimeZoneProvider(), FakeClockFormat()) }
        single<ShareManager> { shareManager }
        // A weak device has no blur: here it would take most of the time (see `screenTest`).
        single<SystemFeatures> { FakeSystemFeatures(deviceTier = DeviceTier.Low) }
        single<ClipboardManager> { FakeClipboardManager() }
        single<DownloadRepository> { downloadRepository }
        single<NotifierManager> { NotifierManagerImpl() }
        single<AuthRepository> { authRepository }
        single<ConnectivityRepository> { connectivityRepository }
        single<PhotoRepository> { FakePhotoRepository(feedPhotos) }
        single<SearchRepository> { FakeSearchRepository() }
        single<TopicRepository> { FakeTopicRepository() }
        single<CollectionRepository> { FakeCollectionRepository() }
        single<UserRepository> { FakeUserRepository(currentUser = SampleData.currentUser) }
        single<RequestStatsRepository> { FakeRequestStatsRepository(SampleData.requestStats) }
        single<UserSettingsRepository> { settingsRepository }
        factory { ObserveUserSettingsUseCase(get(), get()) }
        factory { UpdateUserSettingsUseCase(get(), get()) }
    }

    private val logics = module {
        factory { (scope: CoroutineScope) -> NotifierManagerLogic(scope) }
        factory { RootGraphLogic(get(), get(), get(), get(), get(), get(), get(), get()) }
        factory { DownloadsLogic(get(), get()) }
        factory { SplashLogic(get()) }
        factory { AuthLogic(get()) }
        factory { MainGraphLogic() }
        factory { CollectionsLogic(get(), get()) }
        factory { (initialQuery: String) -> FeedLogic(initialQuery, get(), get(), get(), get(), get()) }
        factory { TopicsLogic(get(), get()) }
        factory { RandomLogic(get(), get()) }
        factory { SettingsLogic(get(), get(), get(), get(), get(), get()) }
        factory { (target: ProfileTarget) -> ProfileLogic(target, get(), get()) }
        factory { (collectionId: String) -> CollectionLogic(collectionId, get(), get(), get()) }
        factory { (photoId: String) ->
            PhotoLogic(photoId, get(), get(), get(), get(), get(), get(), get(), get(), get(), get())
        }
    }

    private companion object {
        /** The first test of a process also loads Compose: on a busy computer that takes more than five seconds. */
        const val TIMEOUT_MILLIS = 20_000L
        const val SETTLE_ROUNDS = 3
        const val FEED_SIZE = 60

        /** Longer than the open menu waits for the mouse to come back. */
        const val FOLD_WAIT_MILLIS = 500L
        const val NO_INTERNET = "No internet connection"

        /** The first card of the feed: a photo is named by its author. */
        const val FEED_PHOTO = "Jane Example"
    }
}