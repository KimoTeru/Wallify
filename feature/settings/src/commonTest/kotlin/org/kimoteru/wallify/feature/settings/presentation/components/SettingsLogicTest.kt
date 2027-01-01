package org.kimoteru.wallify.feature.settings.presentation.components

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.settings.AnimationMode
import org.kimoteru.wallify.core.model.settings.GlassMode
import org.kimoteru.wallify.core.model.settings.GlassSettings
import org.kimoteru.wallify.core.model.settings.HapticSettings
import org.kimoteru.wallify.core.model.settings.HapticStrength
import org.kimoteru.wallify.core.model.settings.MotionSettings
import org.kimoteru.wallify.core.model.settings.PhotoLayout
import org.kimoteru.wallify.core.model.settings.ScreenLayout
import org.kimoteru.wallify.core.model.settings.ThemeMode
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.model.stats.DailyRequests
import org.kimoteru.wallify.core.model.stats.EndpointStat
import org.kimoteru.wallify.core.model.stats.RequestStats
import org.kimoteru.wallify.core.platform.managers.intent.IntentNavigator
import org.kimoteru.wallify.core.platform.managers.system.DeviceTier
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.NotifierManager
import org.kimoteru.wallify.core.presentation.settings.AnimationModeUi
import org.kimoteru.wallify.core.presentation.settings.GlassModeUi
import org.kimoteru.wallify.core.presentation.settings.GlassParameterUi
import org.kimoteru.wallify.core.presentation.settings.GraphicsModeUi
import org.kimoteru.wallify.core.presentation.settings.HapticKindUi
import org.kimoteru.wallify.core.presentation.settings.MotionUi
import org.kimoteru.wallify.core.presentation.settings.toPhotoColumns
import org.kimoteru.wallify.core.presentation.settings.toPresentation
import org.kimoteru.wallify.core.testing.data.user
import org.kimoteru.wallify.core.testing.fake.FakeAppDispatchers
import org.kimoteru.wallify.core.testing.fake.FakeAuthRepository
import org.kimoteru.wallify.core.testing.fake.FakeIntentNavigator
import org.kimoteru.wallify.core.testing.fake.FakeNotifierManager
import org.kimoteru.wallify.core.testing.fake.FakeRequestStatsRepository
import org.kimoteru.wallify.core.testing.fake.FakeSystemFeatures
import org.kimoteru.wallify.core.testing.fake.FakeUserRepository
import org.kimoteru.wallify.core.testing.fake.FakeUserSettingsRepository
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsContract.UiEvent
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsLogicTest {

    private val dispatcher = StandardTestDispatcher()
    private val authRepository = FakeAuthRepository()
    private val statsRepository = FakeRequestStatsRepository()
    private val userRepository = FakeUserRepository()
    private val settingsRepository = FakeUserSettingsRepository()
    private val notifierManager = FakeNotifierManager()

    @BeforeTest
    fun startKoinWithFakes() {
        startKoin {
            modules(
                module {
                    single<AppDispatchers> { FakeAppDispatchers(dispatcher) }
                    single<IntentNavigator> { FakeIntentNavigator() }
                    single<NotifierManager> { notifierManager }
                }
            )
        }
    }

    @AfterTest
    fun stopKoinAfterTest() = stopKoin()

    @Test
    fun everyChoiceIsSavedInItsOwnField() = runTest(dispatcher) {
        val logic = createLogic()

        logic.obtainUiEvent(UiEvent.SelectTheme(ThemeMode.Night.toPresentation()))
        logic.obtainUiEvent(UiEvent.SelectGlass(GlassMode.Frosted.toPresentation()))
        logic.obtainUiEvent(UiEvent.ChangeGlass(GlassParameterUi.Blur, percent = 80))
        logic.obtainUiEvent(UiEvent.SelectAnimationMode(AnimationMode.On.toPresentation()))
        logic.obtainUiEvent(UiEvent.ToggleMotion(MotionUi.Parallax, isOn = false))
        logic.obtainUiEvent(UiEvent.SelectHapticStrength(HapticStrength.Light.toPresentation()))
        logic.obtainUiEvent(UiEvent.ToggleHaptic(HapticKindUi.Gestures, isOn = false))
        logic.obtainUiEvent(UiEvent.SelectPhotoLayout(PhotoLayout.Grid.toPresentation()))
        logic.obtainUiEvent(UiEvent.SelectPhotoColumns(3.toPhotoColumns()))
        logic.obtainUiEvent(UiEvent.SelectScreenLayout(ScreenLayout.Medium.toPresentation()))
        logic.obtainUiEvent(UiEvent.SelectListImageQuality(ImageQuality.Low.toPresentation()))
        logic.obtainUiEvent(UiEvent.SelectDetailImageQuality(ImageQuality.Medium.toPresentation()))
        logic.obtainUiEvent(UiEvent.SelectDownloadImageQuality(ImageQuality.High.toPresentation()))
        logic.obtainUiEvent(UiEvent.SelectLanguage("en"))
        runCurrent()

        assertEquals(
            UserSettings(
                languageTag = "en",
                themeMode = ThemeMode.Night,
                glassMode = GlassMode.Frosted,
                glass = GlassSettings(blur = 80),
                animationMode = AnimationMode.On,
                motion = MotionSettings(isEnabledParallax = false),
                haptics = HapticSettings(strength = HapticStrength.Light, isEnabledGestures = false),
                photoLayout = PhotoLayout.Grid,
                photoColumns = 3,
                screenLayout = ScreenLayout.Medium,
                listImageQuality = ImageQuality.Low,
                detailImageQuality = ImageQuality.Medium,
                downloadImageQuality = ImageQuality.High
            ),
            settingsRepository.settings.value
        )
        assertEquals(ThemeMode.Night.toPresentation(), logic.uiState.value.themeMode)
    }

    @Test
    fun kindsOfMotionAreNotOfferedWithTheAnimationsOff() = runTest(dispatcher) {
        val logic = createLogic()
        runCurrent()
        assertTrue(logic.uiState.value.isMotionAvailable)

        logic.obtainUiEvent(UiEvent.SelectAnimationMode(AnimationMode.Off.toPresentation()))
        runCurrent()

        assertFalse(logic.uiState.value.isMotionAvailable)
        assertEquals(MotionSettings(), settingsRepository.settings.value.motion)
    }

    @Test
    fun slowDeviceStartsWithTheAnimationsOffAndCanTurnThemOn() = runTest(dispatcher) {
        val logic = createLogic(DeviceTier.Low)
        runCurrent()
        assertEquals(AnimationModeUi.Off, logic.uiState.value.animationMode)
        assertFalse(logic.uiState.value.isMotionAvailable)

        logic.obtainUiEvent(UiEvent.SelectAnimationMode(AnimationModeUi.On))
        runCurrent()

        assertEquals(AnimationModeUi.On, logic.uiState.value.animationMode)
        assertTrue(logic.uiState.value.isMotionAvailable)
    }

    @Test
    fun onlyLiquidGlassHasRefractionAndHighlights() = runTest(dispatcher) {
        val logic = createLogic()
        runCurrent()
        assertEquals(GlassParameterUi.entries, logic.uiState.value.glassParameters)

        logic.obtainUiEvent(UiEvent.SelectGlass(GlassMode.Frosted.toPresentation()))
        runCurrent()

        assertEquals(
            listOf(GlassParameterUi.Transparency, GlassParameterUi.Blur),
            logic.uiState.value.glassParameters
        )
    }

    @Test
    fun resetReturnsTheStrengthsOfTheGlassOnly() = runTest(dispatcher) {
        settingsRepository.settings.value = UserSettings(
            glassMode = GlassMode.Frosted,
            glass = GlassSettings(transparency = 10, highlight = 90)
        )
        val logic = createLogic()
        runCurrent()
        assertTrue(logic.uiState.value.canResetGlass)

        logic.obtainUiEvent(UiEvent.ResetGlass)
        runCurrent()

        assertEquals(UserSettings(glassMode = GlassMode.Frosted), settingsRepository.settings.value)
        assertFalse(logic.uiState.value.canResetGlass)
    }

    @Test
    fun listLayoutHasNoChoiceOfColumns() = runTest(dispatcher) {
        val logic = createLogic()
        runCurrent()
        assertTrue(logic.uiState.value.isPhotoColumnsAvailable)

        settingsRepository.settings.value = UserSettings(photoLayout = PhotoLayout.List)
        runCurrent()

        assertFalse(logic.uiState.value.isPhotoColumnsAvailable)
    }

    @Test
    fun failedSaveOffersARepeatOfTheSameChoice() = runTest(dispatcher) {
        settingsRepository.error = ResponseError(message = "disk is full")
        val logic = createLogic()

        logic.obtainUiEvent(UiEvent.SelectLanguage("en"))
        val repeat = assertNotNull(notifierManager.awaitShown().onAction)
        settingsRepository.error = null
        repeat()
        runCurrent()

        assertEquals("en", settingsRepository.settings.value.languageTag)
    }

    @Test
    fun accountFollowsTheSignedInUser() = runTest(dispatcher) {
        val logic = createLogic()
        runCurrent()
        assertNull(logic.uiState.value.account)

        userRepository.currentUser.value = user(email = null)
        runCurrent()
        assertEquals("@jane", logic.uiState.value.account?.subtitle)

        userRepository.currentUser.value = user(email = "jane@example.com")
        runCurrent()
        assertEquals("jane@example.com", logic.uiState.value.account?.subtitle)
    }

    @Test
    fun requestNumbersAreReadyToDraw() = runTest(dispatcher) {
        statsRepository.days = listOf(DailyRequests(day = 1, count = 4), DailyRequests(day = 2, count = 9))
        val logic = createLogic()

        statsRepository.stats.value = RequestStats(
            total = 13,
            endpoints = List(10) { index -> EndpointStat(endpoint = "GET /$index", count = 1) }
        )
        runCurrent()

        val state = logic.uiState.value
        assertEquals(13, state.requestTotal)
        assertEquals(8, state.topEndpoints.size)
        assertEquals(listOf(4L, 9L), state.requestDays)
        assertEquals(13, state.requestDaysTotal)
        assertEquals(9, state.requestDaysMax)
        assertTrue(state.canResetRequestStats)
    }

    @Test
    fun resetClearsTheNumbers() = runTest(dispatcher) {
        statsRepository.stats.value = RequestStats(total = 13)
        val logic = createLogic()

        logic.obtainUiEvent(UiEvent.ResetRequestStats)
        runCurrent()

        assertEquals(0, logic.uiState.value.requestTotal)
        assertFalse(logic.uiState.value.canResetRequestStats)
    }

    @Test
    fun signOutEndsTheSession() = runTest(dispatcher) {
        val logic = createLogic()

        logic.obtainUiEvent(UiEvent.SignOut)
        runCurrent()

        assertEquals(1, authRepository.signOutCalls)
    }

    @Test
    fun graphicsDecideWhichGlassIsOffered() = runTest(dispatcher) {
        val logic = createLogic(DeviceTier.Low)
        runCurrent()
        assertNull(logic.uiState.value.glassMode)
        assertEquals(GraphicsModeUi.Light, logic.uiState.value.deviceGraphics)

        logic.obtainUiEvent(UiEvent.SelectGraphics(GraphicsModeUi.Balanced))
        runCurrent()
        assertEquals(listOf(GlassModeUi.Frosted), logic.uiState.value.glassModes)

        logic.obtainUiEvent(UiEvent.SelectGraphics(GraphicsModeUi.Full))
        runCurrent()
        assertEquals(GlassModeUi.entries, logic.uiState.value.glassModes)
    }

    private fun createLogic(tier: DeviceTier = DeviceTier.High): SettingsLogic = SettingsLogic(
        repository = FakeSettingsScreenRepository(authRepository, userRepository, settingsRepository, statsRepository),
        systemFeatures = FakeSystemFeatures(deviceTier = tier)
    ).apply { onCreate() }
}