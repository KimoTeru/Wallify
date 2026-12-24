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
import org.kimoteru.wallify.core.domain.usecase.settings.ObserveUserSettingsUseCase
import org.kimoteru.wallify.core.domain.usecase.settings.UpdateUserSettingsUseCase
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.settings.PhotoLayout
import org.kimoteru.wallify.core.model.settings.ScreenLayout
import org.kimoteru.wallify.core.model.settings.ThemeMode
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.model.stats.DailyRequests
import org.kimoteru.wallify.core.model.stats.EndpointStat
import org.kimoteru.wallify.core.model.stats.RequestStats
import org.kimoteru.wallify.core.model.user.User
import org.kimoteru.wallify.core.platform.managers.intent.IntentNavigator
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.NotifierManager
import org.kimoteru.wallify.core.presentation.settings.toPhotoColumns
import org.kimoteru.wallify.core.presentation.settings.toPresentation
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsContract.UiEvent
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsLogicTest {

    private val dispatcher = StandardTestDispatcher()
    private val dispatchers = FakeAppDispatchers(dispatcher)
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
                    single<AppDispatchers> { dispatchers }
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

    private fun createLogic(): SettingsLogic = SettingsLogic(
        authRepository = authRepository,
        updateUserSettings = UpdateUserSettingsUseCase(settingsRepository, dispatchers),
        requestStatsRepository = statsRepository,
        userRepository = userRepository,
        observeUserSettings = ObserveUserSettingsUseCase(settingsRepository, dispatchers)
    ).apply { onCreate() }

    private fun user(email: String?): User = User(
        id = "u1",
        username = "jane",
        name = "Jane Example",
        firstName = "Jane",
        lastName = null,
        bio = null,
        location = null,
        portfolioUrl = null,
        instagramUsername = null,
        email = email,
        totalPhotos = 0,
        totalCollections = 0,
        profileImage = null,
        profileUrl = null
    )
}