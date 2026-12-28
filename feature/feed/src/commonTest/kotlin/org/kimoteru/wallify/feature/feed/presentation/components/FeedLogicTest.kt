package org.kimoteru.wallify.feature.feed.presentation.components

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.extensions.Empty
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.domain.usecase.settings.ObserveUserSettingsUseCase
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.PhotoColor
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.SearchOrder
import org.kimoteru.wallify.core.model.photo.SearchPhotosQuery
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.platform.managers.intent.IntentNavigator
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.NotifierManager
import org.kimoteru.wallify.core.testing.fake.FakeAppDispatchers
import org.kimoteru.wallify.core.testing.fake.FakeCollectionRepository
import org.kimoteru.wallify.core.testing.fake.FakeIntentNavigator
import org.kimoteru.wallify.core.testing.fake.FakeNotifierManager
import org.kimoteru.wallify.core.testing.fake.FakePhotoRepository
import org.kimoteru.wallify.core.testing.fake.FakeSearchRepository
import org.kimoteru.wallify.core.testing.fake.FakeTopicRepository
import org.kimoteru.wallify.core.testing.fake.FakeUserSettingsRepository
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.SearchFilters
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.Tab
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

    @Test
    fun collectionAndAuthorOpenTheirScreens() = runTest(dispatcher) {
        val logic = createLogic()
        val events = mutableListOf<FeedNavigationEvent>()
        backgroundScope.launch { logic.navigateEvent.collectLatest { event -> events += event } }

        logic.obtainUiEvent(UiEvent.OpenCollection("7"))
        logic.obtainUiEvent(UiEvent.OpenUser("jane"))

        assertEquals(
            listOf(FeedNavigationEvent.OpenCollection("7"), FeedNavigationEvent.OpenProfile("jane")),
            events
        )
    }

    @Test
    fun screenOfATagOpensWithItsResults() = runTest(dispatcher) {
        val logic = createLogic(initialQuery = "lake")
        collectPhotos(logic)

        assertEquals("lake", logic.uiState.value.queryInput)
        assertTrue(logic.uiState.value.isSearching)
        assertEquals(listOf("lake"), searchRepository.queries.map { it.query })
        assertEquals(0, photoRepository.feedRequests)
    }

    @Test
    fun collectionsAndAuthorsAreSearchedOnlyWhenTheirListIsShown() = runTest(dispatcher) {
        val logic = createLogic(initialQuery = "lake")
        collectPhotos(logic)
        assertTrue(searchRepository.collectionQueries.isEmpty())
        assertTrue(searchRepository.userQueries.isEmpty())

        backgroundScope.launch { logic.collections.collect {} }
        backgroundScope.launch { logic.users.collect {} }

        assertEquals(listOf("lake"), searchRepository.collectionQueries)
        assertEquals(listOf("lake"), searchRepository.userQueries)
    }

    @Test
    fun withoutASearchTextNothingIsAskedForCollectionsAndAuthors() = runTest(dispatcher) {
        val logic = createLogic()

        backgroundScope.launch { logic.collections.collect {} }
        backgroundScope.launch { logic.users.collect {} }

        assertTrue(searchRepository.collectionQueries.isEmpty())
        assertTrue(searchRepository.userQueries.isEmpty())
    }

    @Test
    fun clearedSearchReturnsToThePhotosTab() = runTest(dispatcher) {
        val logic = createLogic(initialQuery = "lake")
        logic.obtainUiEvent(UiEvent.SelectTab(Tab.Users))
        assertEquals(Tab.Users, logic.uiState.value.selectedTab)

        logic.obtainUiEvent(UiEvent.ClearQuery)

        assertEquals(Tab.Photos, logic.uiState.value.selectedTab)
        assertFalse(logic.uiState.value.isSearching)
    }

    @Test
    fun nothingIsAskedForUntilTheScreenShowsIt() = runTest(dispatcher) {
        val logic = createLogic()
        assertEquals(0, photoRepository.feedRequests)

        collectPhotos(logic)
        assertEquals(1, photoRepository.feedRequests)
    }

    @Test
    fun colorOpensTheWallpapersOfThatColor() = runTest(dispatcher) {
        val logic = createLogic()
        collectPhotos(logic)

        logic.obtainUiEvent(UiEvent.OpenColor(PhotoColor.Blue))

        assertEquals(
            listOf(SearchPhotosQuery(query = "wallpaper", color = PhotoColor.Blue)),
            searchRepository.queries
        )
        assertTrue(logic.uiState.value.isSearching)
    }

    @Test
    fun closedSearchReturnsToTheFeedWithoutItsFilters() = runTest(dispatcher) {
        val logic = createLogic()
        logic.obtainUiEvent(UiEvent.OpenColor(PhotoColor.Blue))

        logic.obtainUiEvent(UiEvent.CloseSearch)

        val uiState = logic.uiState.value
        assertFalse(uiState.isSearching)
        assertEquals("", uiState.queryInput)
        assertEquals(SearchFilters(), uiState.filters)
    }

    @Test
    fun topicOpensItsScreen() = runTest(dispatcher) {
        val logic = createLogic()
        val events = mutableListOf<FeedNavigationEvent>()
        backgroundScope.launch { logic.navigateEvent.collectLatest { event -> events += event } }

        logic.obtainUiEvent(UiEvent.OpenTopic("nature"))

        assertEquals(listOf<FeedNavigationEvent>(FeedNavigationEvent.OpenTopic("nature")), events)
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

    private fun TestScope.collectPhotos(logic: FeedLogic) {
        backgroundScope.launch { logic.photos.collect {} }
    }

    private fun createLogic(initialQuery: String = String.Empty): FeedLogic = FeedLogic(
        initialQuery = initialQuery,
        photoRepository = photoRepository,
        topicRepository = FakeTopicRepository(),
        collectionRepository = FakeCollectionRepository(),
        searchRepository = searchRepository,
        observeUserSettings = ObserveUserSettingsUseCase(settingsRepository, dispatchers)
    ).apply { onCreate() }
}