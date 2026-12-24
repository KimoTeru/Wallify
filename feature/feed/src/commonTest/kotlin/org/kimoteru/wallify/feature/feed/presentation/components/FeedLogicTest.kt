package org.kimoteru.wallify.feature.feed.presentation.components

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.extensions.Empty
import org.kimoteru.wallify.core.domain.usecase.settings.ObserveUserSettingsUseCase
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.PhotoColor
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.SearchOrder
import org.kimoteru.wallify.core.model.photo.SearchPhotosQuery
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.platform.managers.intent.IntentNavigator
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.SearchFilters
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiEvent
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

@OptIn(ExperimentalCoroutinesApi::class)
class FeedLogicTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val dispatchers = FakeAppDispatchers(dispatcher)
    private val photoRepository = FakePhotoRepository()
    private val searchRepository = FakeSearchRepository()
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
    fun feedIsShownUntilASearchIsSent() = runTest(dispatcher) {
        val logic = createLogic()
        collectPhotos(logic)

        logic.obtainUiEvent(UiEvent.ChangeQuery("sea"))

        assertEquals(1, photoRepository.feedRequests)
        assertTrue(searchRepository.queries.isEmpty())
    }

    @Test
    fun sentSearchAsksForTheTrimmedText() = runTest(dispatcher) {
        val logic = createLogic()
        collectPhotos(logic)

        logic.obtainUiEvent(UiEvent.ChangeQuery("  sea "))
        logic.obtainUiEvent(UiEvent.Search)

        assertEquals(listOf("sea"), searchRepository.queries.map { it.query })
    }

    @Test
    fun clearedSearchReturnsToTheFeed() = runTest(dispatcher) {
        val logic = createLogic()
        collectPhotos(logic)
        logic.obtainUiEvent(UiEvent.ChangeQuery("sea"))
        logic.obtainUiEvent(UiEvent.Search)

        logic.obtainUiEvent(UiEvent.ClearQuery)

        assertEquals(String.Empty, logic.uiState.value.queryInput)
        assertEquals(2, photoRepository.feedRequests)
    }

    @Test
    fun filtersReachTheSearchOnlyWhenApplied() = runTest(dispatcher) {
        val logic = createLogic()
        collectPhotos(logic)
        logic.obtainUiEvent(UiEvent.ChangeQuery("sea"))
        logic.obtainUiEvent(UiEvent.Search)

        logic.obtainUiEvent(UiEvent.ShowFilters)
        logic.obtainUiEvent(UiEvent.ToggleOrientation(PhotoOrientation.Landscape))
        logic.obtainUiEvent(UiEvent.SelectOrder(SearchOrder.Latest))
        assertEquals(1, searchRepository.queries.size)

        logic.obtainUiEvent(UiEvent.ApplyFilters)

        assertEquals(
            SearchPhotosQuery(
                query = "sea",
                order = SearchOrder.Latest,
                orientation = PhotoOrientation.Landscape
            ),
            searchRepository.queries.last()
        )
    }

    @Test
    fun secondTapClearsTheChosenFilter() = runTest(dispatcher) {
        val logic = createLogic()

        logic.obtainUiEvent(UiEvent.ToggleColor(PhotoColor.Black))
        assertEquals(PhotoColor.Black, logic.uiState.value.draftFilters.color)

        logic.obtainUiEvent(UiEvent.ToggleColor(PhotoColor.Black))
        assertNull(logic.uiState.value.draftFilters.color)
    }

    @Test
    fun closedWithoutApplyingTheDraftIsForgotten() = runTest(dispatcher) {
        val logic = createLogic()
        logic.obtainUiEvent(UiEvent.ShowFilters)
        logic.obtainUiEvent(UiEvent.ToggleColor(PhotoColor.Black))

        logic.obtainUiEvent(UiEvent.HideFilters)
        assertFalse(logic.uiState.value.isFiltersVisible)
        logic.obtainUiEvent(UiEvent.ShowFilters)

        assertEquals(SearchFilters(), logic.uiState.value.draftFilters)
        assertEquals(SearchFilters(), logic.uiState.value.filters)
    }

    @Test
    fun resetClearsTheDraftAndLeavesTheAppliedFilters() = runTest(dispatcher) {
        val logic = createLogic()
        logic.obtainUiEvent(UiEvent.ToggleColor(PhotoColor.Black))
        logic.obtainUiEvent(UiEvent.ApplyFilters)

        logic.obtainUiEvent(UiEvent.ResetFilters)

        assertEquals(SearchFilters(), logic.uiState.value.draftFilters)
        assertEquals(PhotoColor.Black, logic.uiState.value.filters.color)
    }

    @Test
    fun qualityOfTheListsFollowsTheSettings() = runTest(dispatcher) {
        val logic = createLogic()

        settingsRepository.settings.value = UserSettings(listImageQuality = ImageQuality.Low)

        assertEquals(ImageQuality.Low, logic.uiState.value.listImageQuality)
    }

    @Test
    fun photoOpensItsScreen() = runTest(dispatcher) {
        val logic = createLogic()
        val events = mutableListOf<FeedNavigationEvent>()
        backgroundScope.launch { logic.navigateEvent.collectLatest { event -> events += event } }

        logic.obtainUiEvent(UiEvent.OpenPhoto("photo"))

        assertEquals(listOf<FeedNavigationEvent>(FeedNavigationEvent.OpenPhoto("photo")), events)
    }

    private fun TestScope.collectPhotos(logic: FeedLogic) {
        backgroundScope.launch { logic.photos.collect {} }
    }

    private fun createLogic(): FeedLogic = FeedLogic(
        photoRepository = photoRepository,
        searchRepository = searchRepository,
        observeUserSettings = ObserveUserSettingsUseCase(settingsRepository, dispatchers)
    ).apply { onCreate() }
}