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
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.domain.usecase.settings.ObserveUserSettingsUseCase
import org.kimoteru.wallify.core.model.settings.ThemeMode
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.platform.managers.intent.IntentNavigator
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.data.NotifierManagerImpl
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.NotifierManager
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.model.NotifierModel
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.presentation.ui.NotifierManagerContract
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.presentation.ui.NotifierManagerLogic
import org.kimoteru.wallify.core.presentation.settings.toPresentation
import org.kimoteru.wallify.feature.root.presentation.ui.RootGraphContract.UiEvent
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

@OptIn(ExperimentalCoroutinesApi::class)
class RootGraphLogicTest {

    private val dispatcher = StandardTestDispatcher()
    private val dispatchers = FakeAppDispatchers(dispatcher)
    private val connectivityRepository = FakeConnectivityRepository()
    private val authRepository = FakeAuthRepository()
    private val userRepository = FakeUserRepository()
    private val settingsRepository = FakeUserSettingsRepository()
    private val notifierManager = NotifierManagerImpl()

    @BeforeTest
    fun startKoinWithFakes() {
        startKoin {
            modules(
                module {
                    single<AppDispatchers> { dispatchers }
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
        val notice = logic.awaitSnackbar()
        assertNull(notice.onAction)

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
    private suspend fun RootGraphLogic.awaitSnackbar(): NotifierModel =
        uiState.mapNotNull { state -> state.notifierManagerState.notifierModel }.first()

    private fun TestScope.collectNavigation(logic: RootGraphLogic): List<RootGraphNavigationEvent> {
        val events = mutableListOf<RootGraphNavigationEvent>()
        backgroundScope.launch { logic.navigateEvent.collectLatest { event -> events += event } }
        return events
    }

    private fun createLogic(): RootGraphLogic = RootGraphLogic(
        connectivityRepository = connectivityRepository,
        authRepository = authRepository,
        userRepository = userRepository,
        notifierManager = notifierManager,
        observeUserSettings = ObserveUserSettingsUseCase(settingsRepository, dispatchers)
    ).apply { onCreate() }
}