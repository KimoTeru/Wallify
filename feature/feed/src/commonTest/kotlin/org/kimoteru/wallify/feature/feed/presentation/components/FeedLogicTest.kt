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
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.PhotoColor
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.SearchOrder
import org.kimoteru.wallify.core.model.photo.SearchPhotosQuery
import org.kimoteru.wallify.core.platform.managers.intent.IntentNavigator
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.NotifierManager
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.testing.fake.FakeAppDispatchers
import org.kimoteru.wallify.core.testing.fake.FakeIntentNavigator
import org.kimoteru.wallify.core.testing.fake.FakeNotifierManager
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedArgs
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
    private val repository = FakeFeedScreenRepository()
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

        logic.obtainUiEvent(UiEvent.UpdateQuery("sea"))

        assertEquals(listOf(String.Empty), askedTexts())
    }

    @Test
    fun sentSearchAsksForTheTrimmedText() = runTest(dispatcher) {
        val logic = createLogic()
        collectPhotos(logic)

        logic.obtainUiEvent(UiEvent.UpdateQuery("  sea "))
        logic.obtainUiEvent(UiEvent.Search)

        assertEquals(listOf(String.Empty, "sea"), askedTexts())
    }

    @Test
    fun clearedSearchReturnsToTheFeed() = runTest(dispatcher) {
        val logic = createLogic()
        collectPhotos(logic)
        logic.obtainUiEvent(UiEvent.UpdateQuery("sea"))
        logic.obtainUiEvent(UiEvent.Search)

        logic.obtainUiEvent(UiEvent.ClearQuery)

        assertEquals(String.Empty, logic.uiState.value.queryInput)
        assertEquals(listOf(String.Empty, "sea", String.Empty), askedTexts())
    }

    @Test
    fun filtersReachTheSearchOnlyWhenApplied() = runTest(dispatcher) {
        val logic = createLogic()
        collectPhotos(logic)
        logic.obtainUiEvent(UiEvent.UpdateQuery("sea"))
        logic.obtainUiEvent(UiEvent.Search)

        logic.obtainUiEvent(UiEvent.ShowFilters)
        logic.obtainUiEvent(UiEvent.ToggleOrientation(PhotoOrientation.Landscape))
        logic.obtainUiEvent(UiEvent.SelectOrder(SearchOrder.Latest))
        assertEquals(2, repository.photoQueries.size)

        logic.obtainUiEvent(UiEvent.ApplyFilters)

        assertEquals(
            SearchPhotosQuery(
                query = "sea",
                order = SearchOrder.Latest,
                orientation = PhotoOrientation.Landscape
            ),
            repository.photoQueries.last()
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
        assertFalse(logic.uiState.value.isVisibleFilters)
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

        repository.listImageQuality.value = ImageQuality.Low

        assertEquals(ImageQuality.Low, logic.uiState.value.listImageQuality)
    }

    @Test
    fun photoOpensItsScreen() = runTest(dispatcher) {
        val logic = createLogic()
        val events = mutableListOf<FeedNavigationEvent>()
        backgroundScope.launch { logic.navigateEvent.collectLatest { event -> events += event } }

        val card = PhotoCardUi(id = "photo", imageUrl = "", lowImageUrl = "", aspectRatio = null, colorArgb = null)

        logic.obtainUiEvent(UiEvent.OpenPhoto(card))

        assertEquals(listOf<FeedNavigationEvent>(FeedNavigationEvent.OpenPhoto(card)), events)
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
        val logic = createLogic(FeedArgs("lake"))
        collectPhotos(logic)

        assertEquals("lake", logic.uiState.value.queryInput)
        assertTrue(logic.uiState.value.isSearching)
        assertEquals(listOf("lake"), askedTexts())
    }

    @Test
    fun collectionsAndAuthorsAreSearchedOnlyWhenTheirListIsShown() = runTest(dispatcher) {
        val logic = createLogic(FeedArgs("lake"))
        collectPhotos(logic)
        assertTrue(repository.collectionQueries.isEmpty())
        assertTrue(repository.userQueries.isEmpty())

        backgroundScope.launch { logic.collections.collect {} }
        backgroundScope.launch { logic.users.collect {} }

        assertEquals(listOf("lake"), repository.collectionQueries)
        assertEquals(listOf("lake"), repository.userQueries)
    }

    @Test
    fun clearedSearchReturnsToThePhotosTab() = runTest(dispatcher) {
        val logic = createLogic(FeedArgs("lake"))
        logic.obtainUiEvent(UiEvent.SelectTab(Tab.Users))
        assertEquals(Tab.Users, logic.uiState.value.selectedTab)

        logic.obtainUiEvent(UiEvent.ClearQuery)

        assertEquals(Tab.Photos, logic.uiState.value.selectedTab)
        assertFalse(logic.uiState.value.isSearching)
    }

    @Test
    fun nothingIsAskedForUntilTheScreenShowsIt() = runTest(dispatcher) {
        val logic = createLogic()
        assertTrue(repository.photoQueries.isEmpty())

        collectPhotos(logic)
        assertEquals(1, repository.photoQueries.size)
    }

    @Test
    fun colorOpensTheWallpapersOfThatColor() = runTest(dispatcher) {
        val logic = createLogic()
        collectPhotos(logic)

        logic.obtainUiEvent(UiEvent.OpenColor(PhotoColor.Blue))

        assertEquals(
            SearchPhotosQuery(query = "wallpaper", color = PhotoColor.Blue),
            repository.photoQueries.last()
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

        logic.obtainUiEvent(UiEvent.ListRefreshError(listKey = 1, error = ResponseError("down", 500), hasItems = true))
        assertNotNull(notifierManager.awaitShown().onAction)()
        assertEquals(setOf(1L), logic.uiState.value.listRetries)

        logic.obtainUiEvent(UiEvent.ListRefreshRetried(listKey = 1))
        assertTrue(logic.uiState.value.listRetries.isEmpty())
    }

    private fun TestScope.collectPhotos(logic: FeedLogic) {
        backgroundScope.launch { logic.photos.collect {} }
    }

    /** The texts the photos were asked for, in order; a blank one is the feed. */
    private fun askedTexts(): List<String> = repository.photoQueries.map { query -> query.query }

    private fun createLogic(args: FeedArgs = FeedArgs()): FeedLogic = FeedLogic(
        args = args,
        repository = repository
    ).apply { onCreate() }
}