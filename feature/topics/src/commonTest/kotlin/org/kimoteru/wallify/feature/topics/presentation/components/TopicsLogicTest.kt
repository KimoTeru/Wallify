package org.kimoteru.wallify.feature.topics.presentation.components

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.domain.usecase.settings.ObserveUserSettingsUseCase
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.PhotosOrder
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.model.topic.TopicsOrder
import org.kimoteru.wallify.core.platform.managers.intent.IntentNavigator
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.NotifierManager
import org.kimoteru.wallify.core.testing.fake.FakeAppDispatchers
import org.kimoteru.wallify.core.testing.fake.FakeIntentNavigator
import org.kimoteru.wallify.core.testing.fake.FakeNotifierManager
import org.kimoteru.wallify.core.testing.fake.FakeTopicRepository
import org.kimoteru.wallify.core.testing.fake.FakeUserSettingsRepository
import org.kimoteru.wallify.feature.topics.presentation.ui.TopicsContract.UiEvent
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

@OptIn(ExperimentalCoroutinesApi::class)
class TopicsLogicTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val dispatchers = FakeAppDispatchers(dispatcher)
    private val topicRepository = FakeTopicRepository()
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
    fun photosWaitForATopic() = runTest(dispatcher) {
        val logic = createLogic()

        collectPhotos(logic)

        assertEquals(listOf<TopicsOrder?>(TopicsOrder.Featured), topicRepository.topicOrders)
        assertTrue(topicRepository.photoRequests.isEmpty())
    }

    @Test
    fun firstTopicIsChosenByItself() = runTest(dispatcher) {
        val logic = createLogic()
        collectPhotos(logic)

        logic.obtainUiEvent(UiEvent.FirstTopicShown("nature"))

        assertEquals("nature", logic.uiState.value.selectedSlug)
        assertEquals(listOf("nature"), topicRepository.photoRequests)
    }

    @Test
    fun refreshedListOfTopicsKeepsTheChosenOne() = runTest(dispatcher) {
        val logic = createLogic()
        collectPhotos(logic)
        logic.obtainUiEvent(UiEvent.FirstTopicShown("nature"))
        logic.obtainUiEvent(UiEvent.SelectTopic("travel"))

        logic.obtainUiEvent(UiEvent.FirstTopicShown("animals"))

        assertEquals("travel", logic.uiState.value.selectedSlug)
        assertEquals(listOf("nature", "travel"), topicRepository.photoRequests)
    }

    @Test
    fun sameTopicIsNotAskedForAgain() = runTest(dispatcher) {
        val logic = createLogic()
        collectPhotos(logic)

        logic.obtainUiEvent(UiEvent.SelectTopic("travel"))
        logic.obtainUiEvent(UiEvent.SelectTopic("travel"))
        settingsRepository.settings.value = UserSettings(listImageQuality = ImageQuality.Low)

        assertEquals(ImageQuality.Low, logic.uiState.value.listImageQuality)
        assertEquals(listOf("travel"), topicRepository.photoRequests)
    }

    @Test
    fun filtersAskForThePhotosAgainAndStayForTheNextTopic() = runTest(dispatcher) {
        val logic = createLogic()
        collectPhotos(logic)
        logic.obtainUiEvent(UiEvent.SelectTopic("nature"))

        logic.obtainUiEvent(UiEvent.ToggleOrientation(PhotoOrientation.Portrait))
        logic.obtainUiEvent(UiEvent.SelectOrder(PhotosOrder.Popular))
        logic.obtainUiEvent(UiEvent.SelectTopic("travel"))

        assertEquals(listOf("nature", "nature", "nature", "travel"), topicRepository.photoRequests)
        assertEquals(PhotoOrientation.Portrait to PhotosOrder.Popular, topicRepository.photoFilters.last())
    }

    @Test
    fun secondTapShowsEveryOrientation() = runTest(dispatcher) {
        val logic = createLogic()

        repeat(2) { logic.obtainUiEvent(UiEvent.ToggleOrientation(PhotoOrientation.Portrait)) }

        assertNull(logic.uiState.value.orientation)
    }

    @Test
    fun photoOpensItsScreen() = runTest(dispatcher) {
        val logic = createLogic()
        val events = mutableListOf<TopicsNavigationEvent>()
        backgroundScope.launch { logic.navigateEvent.collectLatest { event -> events += event } }

        logic.obtainUiEvent(UiEvent.OpenPhoto("photo"))

        assertEquals(listOf<TopicsNavigationEvent>(TopicsNavigationEvent.OpenPhoto("photo")), events)
    }

    @Test
    fun failedRefreshIsRepeatedByTheListOnScreen() = runTest(dispatcher) {
        val logic = createLogic()

        logic.obtainUiEvent(UiEvent.ListRefreshError(list = 1, error = ResponseError("down", 500), hasItems = true))
        assertNotNull(notifierManager.awaitShown().onAction)()
        assertEquals(setOf(1L), logic.uiState.value.listRetries)

        logic.obtainUiEvent(UiEvent.ListRefreshRetried(list = 1))
        assertTrue(logic.uiState.value.listRetries.isEmpty())
    }

    private fun TestScope.collectPhotos(logic: TopicsLogic) {
        backgroundScope.launch { logic.photos.collect {} }
    }

    private fun createLogic(): TopicsLogic = TopicsLogic(
        topicRepository = topicRepository,
        observeUserSettings = ObserveUserSettingsUseCase(settingsRepository, dispatchers)
    ).apply { onCreate() }
}