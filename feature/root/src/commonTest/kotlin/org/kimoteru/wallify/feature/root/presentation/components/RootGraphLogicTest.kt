package org.kimoteru.wallify.feature.root.presentation.components

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.jetbrains.compose.resources.getString
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.domain.repository.DownloadResult
import org.kimoteru.wallify.core.domain.repository.WallpaperResult
import org.kimoteru.wallify.core.model.download.DownloadStatus
import org.kimoteru.wallify.core.model.download.PhotoDownload
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.settings.AnimationMode
import org.kimoteru.wallify.core.model.settings.ThemeMode
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.model.wallpaper.WallpaperCrop
import org.kimoteru.wallify.core.model.wallpaper.WallpaperPlacement
import org.kimoteru.wallify.core.model.wallpaper.WallpaperScreen
import org.kimoteru.wallify.core.platform.managers.intent.IntentNavigator
import org.kimoteru.wallify.core.platform.managers.system.DeviceTier
import org.kimoteru.wallify.core.platform.managers.system.SystemFeatures
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.data.NotifierManagerImpl
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.NotifierManager
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.model.NotifierModel
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.presentation.ui.NotifierManagerContract
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.presentation.ui.NotifierManagerLogic
import org.kimoteru.wallify.core.presentation.settings.AnimationModeUi
import org.kimoteru.wallify.core.presentation.settings.toPresentation
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.downloads_saved
import org.kimoteru.wallify.core.testing.data.photo
import org.kimoteru.wallify.core.testing.fake.FakeAppDispatchers
import org.kimoteru.wallify.core.testing.fake.FakeAuthRepository
import org.kimoteru.wallify.core.testing.fake.FakeConnectivityRepository
import org.kimoteru.wallify.core.testing.fake.FakeDownloadRepository
import org.kimoteru.wallify.core.testing.fake.FakeIntentNavigator
import org.kimoteru.wallify.core.testing.fake.FakeSystemFeatures
import org.kimoteru.wallify.core.testing.fake.FakeUserRepository
import org.kimoteru.wallify.core.testing.fake.FakeUserSettingsRepository
import org.kimoteru.wallify.core.testing.fake.FakeWallpaperRepository
import org.kimoteru.wallify.feature.root.presentation.ui.RootGraphContract.UiEvent
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

@OptIn(ExperimentalCoroutinesApi::class)
class RootGraphLogicTest {

    private val dispatcher = StandardTestDispatcher()
    private val connectivityRepository = FakeConnectivityRepository()
    private val authRepository = FakeAuthRepository()
    private val userRepository = FakeUserRepository()
    private val settingsRepository = FakeUserSettingsRepository()
    private val downloadRepository = FakeDownloadRepository(downloads = listOf(DOWNLOAD))
    private val wallpaperRepository = FakeWallpaperRepository()
    private val notifierManager = NotifierManagerImpl()
    private val repository = FakeRootGraphScreenRepository(
        authRepository = authRepository,
        settingsRepository = settingsRepository,
        userRepository = userRepository,
        downloadRepository = downloadRepository,
        wallpaperRepository = wallpaperRepository,
        connectivityRepository = connectivityRepository
    )

    @BeforeTest
    fun startKoinWithFakes() {
        startKoin {
            modules(
                module {
                    single<AppDispatchers> { FakeAppDispatchers(dispatcher) }
                    single<IntentNavigator> { FakeIntentNavigator() }
                    single<NotifierManager> { notifierManager }
                    factory { (scope: CoroutineScope) -> NotifierManagerLogic(scope) }
                }
            )
        }
    }

    @AfterTest
    fun stopKoinAfterTest() = stopKoin()

    @Test
    fun sessionDecidesTheScreenOnlyAfterTheSplash() = runTest(dispatcher) {
        val logic = createLogic()
        val events = collectNavigation(logic)
        authRepository.session.emit(true)
        runCurrent()
        assertTrue(events.isEmpty())

        logic.onSplashFinished()
        runCurrent()

        assertEquals(listOf<RootGraphNavigationEvent>(RootGraphNavigationEvent.Main), events)
    }

    @Test
    fun screenFollowsTheSessionAndIgnoresItsRepeats() = runTest(dispatcher) {
        val logic = createLogic()
        val events = collectNavigation(logic)
        logic.onSplashFinished()

        listOf(false, false, true, true, false).forEach { isSignedIn ->
            authRepository.session.emit(isSignedIn)
            runCurrent()
        }

        assertEquals(
            listOf(RootGraphNavigationEvent.Auth, RootGraphNavigationEvent.Main, RootGraphNavigationEvent.Auth),
            events
        )
    }

    @Test
    fun offlineNoticeStaysUntilTheConnectionReturns() = runTest(dispatcher) {
        val logic = createLogic()
        connectivityRepository.isOnline.value = false
        assertNull(logic.awaitSnackbar().onAction)

        advanceTimeBy(30.minutes)
        assertNotNull(logic.snackbar)

        connectivityRepository.isOnline.value = true
        runCurrent()

        assertNull(logic.snackbar)
    }

    @Test
    fun snackbarOfAScreenIsNotShownOffline() = runTest(dispatcher) {
        val logic = createLogic()
        connectivityRepository.isOnline.value = false
        val notice = logic.awaitSnackbar()

        notifierManager.showLong("failed")
        runCurrent()

        assertEquals(notice, logic.snackbar)
    }

    @Test
    fun snackbarClosesByItself() = runTest(dispatcher) {
        val logic = createLogic()
        notifierManager.showShort("saved")
        runCurrent()
        assertEquals("saved", logic.snackbar?.message)

        advanceTimeBy(1.minutes)

        assertNull(logic.snackbar)
    }

    @Test
    fun actionOfASnackbarRunsOnceAndClosesIt() = runTest(dispatcher) {
        val logic = createLogic()
        var actions = 0
        notifierManager.showWithAction("failed", "Repeat") { actions++ }
        runCurrent()

        repeat(2) { logic.obtainUiEvent(UiEvent.NotifierManagerEvent(NotifierManagerContract.UiEvent.PerformAction)) }
        runCurrent()

        assertEquals(1, actions)
        assertNull(logic.snackbar)
    }

    @Test
    fun failedLoadOfTheUserOffersARepeat() = runTest(dispatcher) {
        val logic = createLogic()
        userRepository.currentUserLoadError.value = ResponseError(message = "down", code = 500)

        logic.awaitSnackbar()
        logic.obtainUiEvent(UiEvent.NotifierManagerEvent(NotifierManagerContract.UiEvent.PerformAction))
        runCurrent()

        assertEquals(1, userRepository.retries)
    }

    @Test
    fun savedSettingsReachTheApp() = runTest(dispatcher) {
        settingsRepository.settings.value = UserSettings(themeMode = ThemeMode.Night, photoColumns = 3)
        val logic = createLogic()
        assertFalse(logic.uiState.value.isSettingsLoaded)

        runCurrent()

        val state = logic.uiState.value
        assertTrue(state.isSettingsLoaded)
        assertEquals(ThemeMode.Night.toPresentation(), state.themeMode)
        assertEquals(3, state.photoColumns)
    }

    @Test
    fun stringsFollowTheLanguageOfTheSettings() = runTest(dispatcher) {
        settingsRepository.settings.value = UserSettings(languageTag = "ru")
        createLogic()
        runCurrent()
        assertEquals("Фото сохранено", getString(Res.string.downloads_saved))

        settingsRepository.settings.value = UserSettings(languageTag = "en")
        runCurrent()

        assertEquals("The photo is saved", getString(Res.string.downloads_saved))
    }

    /** The frame of a window cannot be changed once it is shown, so the first state has to be right already. */
    @Test
    fun systemFeaturesAreKnownBeforeAndAfterTheSettings() = runTest(dispatcher) {
        val logic = createLogic(FakeSystemFeatures(hasSystemFrame = true, hasCommandKey = true))
        val first = logic.uiState.value

        runCurrent()
        val loaded = logic.uiState.value

        assertFalse(first.isSettingsLoaded)
        assertTrue(loaded.isSettingsLoaded)
        assertTrue(first.hasSystemFrame && first.hasCommandKey)
        assertTrue(loaded.hasSystemFrame && loaded.hasCommandKey)
    }

    @Test
    fun slowDeviceHasNoAnimationsFromTheFirstState() = runTest(dispatcher) {
        val logic = createLogic(FakeSystemFeatures(deviceTier = DeviceTier.Low))
        assertEquals(AnimationModeUi.Off, logic.uiState.value.animationMode)

        runCurrent()
        assertEquals(AnimationModeUi.Off, logic.uiState.value.animationMode)

        settingsRepository.settings.value = UserSettings(animationMode = AnimationMode.On)
        runCurrent()
        assertEquals(AnimationModeUi.On, logic.uiState.value.animationMode)
    }

    @Test
    fun connectionIsWatchedOnlyInTheForeground() = runTest(dispatcher) {
        val logic = createLogic()

        logic.onResume()
        assertTrue(connectivityRepository.isStarted)

        logic.onPause()
        assertFalse(connectivityRepository.isStarted)
    }

    private val RootGraphLogic.snackbar: NotifierModel?
        get() = uiState.value.notifierManagerState.notifierModel

    /** The text of the snackbar comes from the resources, which are read on another thread. */
    @Test
    fun savedPhotoIsShownFromTheSnackbar() = runTest(dispatcher) {
        val logic = createLogic()
        runCurrent()

        downloadRepository.results.emit(DownloadResult.Saved(DOWNLOAD))
        assertNotNull(logic.awaitSnackbar().onAction).invoke()
        runCurrent()

        assertEquals(listOf(DOWNLOAD.id), repository.shownDownloads)
    }

    @Test
    fun failedDownloadIsRepeatedFromTheSnackbar() = runTest(dispatcher) {
        val logic = createLogic()
        runCurrent()

        downloadRepository.results.emit(DownloadResult.Failed(DOWNLOAD, ResponseError(message = "down", code = 500)))
        assertNotNull(logic.awaitSnackbar().onAction).invoke()
        runCurrent()

        assertEquals(DownloadStatus.Waiting, downloadRepository.downloads.value.single().status)
    }

    @Test
    fun changedWallpaperIsToldWithItsPhoto() = runTest(dispatcher) {
        val logic = createLogic()
        runCurrent()

        wallpaperRepository.results.emit(WallpaperResult.Changed(photo("lake")))

        assertEquals(photo("lake").urls.small, logic.awaitSnackbar().imageUrl)
    }

    @Test
    fun failedWallpaperIsRepeatedFromTheSnackbar() = runTest(dispatcher) {
        val logic = createLogic()
        runCurrent()

        val placement = WallpaperPlacement(
            mapOf(WallpaperScreen.Lock to WallpaperCrop(left = 0f, top = 0f, right = 0.5f, bottom = 1f)),
            screenRatio = 0.5f
        )
        wallpaperRepository.results.emit(
            WallpaperResult.Failed(photo("lake"), placement, ResponseError(message = "refused"))
        )
        assertNotNull(logic.awaitSnackbar().onAction).invoke()
        runCurrent()

        assertEquals(listOf("lake"), wallpaperRepository.requested)
        assertEquals(listOf(placement), wallpaperRepository.placements)
    }

    private suspend fun RootGraphLogic.awaitSnackbar(): NotifierModel =
        uiState.mapNotNull { state -> state.notifierManagerState.notifierModel }.first()

    private fun TestScope.collectNavigation(logic: RootGraphLogic): List<RootGraphNavigationEvent> {
        val events = mutableListOf<RootGraphNavigationEvent>()
        backgroundScope.launch { logic.navigateEvent.collectLatest { event -> events += event } }
        return events
    }

    private fun createLogic(systemFeatures: SystemFeatures = FakeSystemFeatures()): RootGraphLogic = RootGraphLogic(
        repository = repository,
        notifierManager = notifierManager,
        systemFeatures = systemFeatures
    ).apply { onCreate() }

    private companion object {
        val DOWNLOAD = PhotoDownload(
            id = "lake-High",
            photoId = "lake",
            author = "Jane Example",
            previewUrl = "",
            quality = ImageQuality.High,
            status = DownloadStatus.Failed
        )
    }
}