package org.kimoteru.wallify.feature.random.presentation.components

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.domain.usecase.settings.ObserveUserSettingsUseCase
import org.kimoteru.wallify.core.model.photo.ContentFilter
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.RandomPhotoQuery
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.platform.managers.intent.IntentNavigator
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.NotifierManager
import org.kimoteru.wallify.core.testing.data.photo
import org.kimoteru.wallify.core.testing.fake.FakeAppDispatchers
import org.kimoteru.wallify.core.testing.fake.FakeIntentNavigator
import org.kimoteru.wallify.core.testing.fake.FakeNotifierManager
import org.kimoteru.wallify.core.testing.fake.FakePhotoRepository
import org.kimoteru.wallify.core.testing.fake.FakeUserSettingsRepository
import org.kimoteru.wallify.feature.random.presentation.ui.RandomContract.UiEvent
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

@OptIn(ExperimentalCoroutinesApi::class)
class RandomLogicTest {

    private val dispatcher = StandardTestDispatcher()
    private val dispatchers = FakeAppDispatchers(dispatcher)
    private val photoRepository = FakePhotoRepository()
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
    fun openedScreenShowsTheSavedSet() = runTest(dispatcher) {
        photoRepository.answer = { Response.Success(listOf(photo("a"), photo("b"))) }

        val logic = createLogic()
        runCurrent()

        val state = logic.uiState.value
        assertEquals(listOf("a", "b"), state.photos.map { it.id })
        assertFalse(state.isLoading)
        assertEquals(listOf(false), photoRepository.requests)
    }

    @Test
    fun photoRepeatedInASetIsShownOnce() = runTest(dispatcher) {
        photoRepository.answer = { Response.Success(listOf(photo("a"), photo("b"), photo("a"))) }

        val logic = createLogic()
        runCurrent()

        assertEquals(listOf("a", "b"), logic.uiState.value.photos.map { it.id })
    }

    @Test
    fun shuffleAsksForANewSet() = runTest(dispatcher) {
        photoRepository.answer = { Response.Success(listOf(photo("a"))) }
        val logic = createLogic()
        runCurrent()
        photoRepository.answer = { Response.Success(listOf(photo("b"))) }

        logic.obtainUiEvent(UiEvent.Shuffle)
        runCurrent()

        assertEquals(listOf("b"), logic.uiState.value.photos.map { it.id })
        assertEquals(listOf(false, true), photoRepository.requests)
    }

    @Test
    fun quickPressesAreOneRequest() = runTest(dispatcher) {
        val logic = createLogic()
        runCurrent()
        val answer = CompletableDeferred<Response<List<Photo>>>()
        photoRepository.answer = { answer.await() }

        repeat(3) { logic.obtainUiEvent(UiEvent.Shuffle) }
        runCurrent()

        assertTrue(logic.uiState.value.isLoading)
        assertEquals(2, photoRepository.requests.size)
    }

    @Test
    fun filtersAskForTheirOwnSet() = runTest(dispatcher) {
        val logic = createLogic()
        runCurrent()

        logic.obtainUiEvent(UiEvent.ToggleOrientation(PhotoOrientation.Portrait))
        runCurrent()
        logic.obtainUiEvent(UiEvent.ToggleStrictContent)
        runCurrent()

        assertEquals(
            listOf(
                RandomPhotoQuery(),
                RandomPhotoQuery(orientation = PhotoOrientation.Portrait),
                RandomPhotoQuery(orientation = PhotoOrientation.Portrait, contentFilter = ContentFilter.High)
            ),
            photoRepository.queries
        )
        assertEquals(listOf(false, false, false), photoRepository.requests)
    }

    @Test
    fun filterChosenDuringALoadReplacesIt() = runTest(dispatcher) {
        val oldAnswer = CompletableDeferred<Response<List<Photo>>>()
        photoRepository.answer = { oldAnswer.await() }
        val logic = createLogic()
        runCurrent()
        photoRepository.answer = { Response.Success(listOf(photo("b"))) }

        logic.obtainUiEvent(UiEvent.ToggleOrientation(PhotoOrientation.Portrait))
        runCurrent()
        oldAnswer.complete(Response.Success(listOf(photo("a"))))
        runCurrent()

        assertEquals(listOf("b"), logic.uiState.value.photos.map { it.id })
        assertFalse(logic.uiState.value.isLoading)
    }

    @Test
    fun failureWithoutPhotosTakesTheirPlace() = runTest(dispatcher) {
        photoRepository.answer = { Response.Error(FAILURE) }

        val logic = createLogic()
        runCurrent()

        assertEquals(FAILURE, logic.uiState.value.error)
        assertFalse(logic.uiState.value.isLoading)
        assertTrue(notifierManager.shown.value.isEmpty())
    }

    @Test
    fun failedShuffleKeepsThePhotosAndOffersARepeat() = runTest(dispatcher) {
        photoRepository.answer = { Response.Success(listOf(photo("a"))) }
        val logic = createLogic()
        runCurrent()
        photoRepository.answer = { Response.Error(FAILURE) }

        logic.obtainUiEvent(UiEvent.Shuffle)
        val repeat = assertNotNull(notifierManager.awaitShown().onAction)
        runCurrent()
        assertEquals(listOf("a"), logic.uiState.value.photos.map { it.id })

        photoRepository.answer = { Response.Success(listOf(photo("b"))) }
        repeat()
        runCurrent()

        assertEquals(listOf("b"), logic.uiState.value.photos.map { it.id })
        assertNull(logic.uiState.value.error)
    }

    @Test
    fun anotherQualityChangesTheAddressesWithoutARequest() = runTest(dispatcher) {
        photoRepository.answer = { Response.Success(listOf(photo("a"))) }
        val logic = createLogic()
        runCurrent()
        val medium = logic.uiState.value.photos

        settingsRepository.settings.value = UserSettings(listImageQuality = ImageQuality.Low)
        runCurrent()

        assertTrue(logic.uiState.value.photos != medium)
        assertEquals(1, photoRepository.requests.size)
    }

    @Test
    fun photoOpensItsScreen() = runTest(dispatcher) {
        val logic = createLogic()
        val events = mutableListOf<RandomNavigationEvent>()
        backgroundScope.launch { logic.navigateEvent.collectLatest { event -> events += event } }

        logic.obtainUiEvent(UiEvent.OpenPhoto("photo"))
        runCurrent()

        assertEquals(listOf<RandomNavigationEvent>(RandomNavigationEvent.OpenPhoto("photo")), events)
    }

    private fun createLogic(): RandomLogic = RandomLogic(
        photoRepository = photoRepository,
        observeUserSettings = ObserveUserSettingsUseCase(settingsRepository, dispatchers)
    ).apply { onCreate() }

    private companion object {
        val FAILURE = ResponseError(message = "down", code = 500)
    }
}