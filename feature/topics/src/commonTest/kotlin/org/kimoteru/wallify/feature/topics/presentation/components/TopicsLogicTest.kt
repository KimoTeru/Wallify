package org.kimoteru.wallify.feature.topics.presentation.components

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.domain.usecase.settings.ObserveUserSettingsUseCase
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.model.topic.TopicsOrder
import org.kimoteru.wallify.core.platform.managers.intent.IntentNavigator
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

    @BeforeTest
    fun startKoinWithFakes() {
        startKoin {
            modules(
                module {
                    single<AppDispatchers> { dispatchers }
                    single<IntentNavigator> { FakeIntentNavigator() }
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
    fun photoOpensItsScreen() = runTest(dispatcher) {
        val logic = createLogic()
        val events = mutableListOf<TopicsNavigationEvent>()
        backgroundScope.launch { logic.navigateEvent.collectLatest { event -> events += event } }

        logic.obtainUiEvent(UiEvent.OpenPhoto("photo"))

        assertEquals(listOf<TopicsNavigationEvent>(TopicsNavigationEvent.OpenPhoto("photo")), events)
    }

    private fun TestScope.collectPhotos(logic: TopicsLogic) {
        backgroundScope.launch { logic.photos.collect {} }
    }

    private fun createLogic(): TopicsLogic = TopicsLogic(
        topicRepository = topicRepository,
        observeUserSettings = ObserveUserSettingsUseCase(settingsRepository, dispatchers)
    ).apply { onCreate() }
}