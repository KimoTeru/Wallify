package org.kimoteru.wallify.feature.collections.presentation.components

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
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.platform.managers.intent.IntentNavigator
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.NotifierManager
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.testing.data.collection
import org.kimoteru.wallify.core.testing.data.user
import org.kimoteru.wallify.core.testing.fake.FakeAppDispatchers
import org.kimoteru.wallify.core.testing.fake.FakeCollectionRepository
import org.kimoteru.wallify.core.testing.fake.FakeIntentNavigator
import org.kimoteru.wallify.core.testing.fake.FakeNotifierManager
import org.kimoteru.wallify.core.testing.fake.SavedCollection
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionArgs
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionForm.Change
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionsContract
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

@OptIn(ExperimentalCoroutinesApi::class)
class CollectionLogicsTest {

    private val dispatcher = StandardTestDispatcher()
    private val dispatchers = FakeAppDispatchers(dispatcher)
    private val collectionRepository = FakeCollectionRepository()
    private val screenRepository = FakeCollectionScreenRepository(collectionRepository)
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
    fun createdCollectionClosesTheFormAndOpens() = runTest(dispatcher) {
        collectionRepository.saveAnswer = { Response.Success(collection(id = "9")) }
        val logic = createListLogic()
        val events = mutableListOf<CollectionsNavigationEvent>()
        backgroundScope.launch { logic.navigateEvent.collectLatest { event -> events += event } }

        logic.obtainUiEvent(CollectionsContract.UiEvent.ShowForm)
        logic.obtainUiEvent(CollectionsContract.UiEvent.UpdateForm(Change.Title(" Sea ")))
        logic.obtainUiEvent(CollectionsContract.UiEvent.UpdateForm(Change.Privacy(isPrivate = true)))
        logic.obtainUiEvent(CollectionsContract.UiEvent.SaveForm)
        runCurrent()

        assertEquals(listOf(SavedCollection("Sea", null, true)), collectionRepository.saved)
        assertNull(logic.uiState.value.form)
        assertEquals(listOf<CollectionsNavigationEvent>(CollectionsNavigationEvent.OpenCollection("9")), events)
    }

    @Test
    fun collectionWithoutATitleIsNotCreated() = runTest(dispatcher) {
        val logic = createListLogic()

        logic.obtainUiEvent(CollectionsContract.UiEvent.ShowForm)
        logic.obtainUiEvent(CollectionsContract.UiEvent.UpdateForm(Change.Title(" ")))
        logic.obtainUiEvent(CollectionsContract.UiEvent.SaveForm)
        runCurrent()

        assertTrue(collectionRepository.saved.isEmpty())
        assertNotNull(logic.uiState.value.form)
    }

    @Test
    fun secondPressOnSaveCreatesNoSecondCollection() = runTest(dispatcher) {
        val answer = CompletableDeferred<Response<PhotoCollection>>()
        collectionRepository.saveAnswer = { answer.await() }
        val logic = createListLogic()
        logic.obtainUiEvent(CollectionsContract.UiEvent.ShowForm)
        logic.obtainUiEvent(CollectionsContract.UiEvent.UpdateForm(Change.Title("Sea")))

        logic.obtainUiEvent(CollectionsContract.UiEvent.SaveForm)
        runCurrent()
        logic.obtainUiEvent(CollectionsContract.UiEvent.SaveForm)
        runCurrent()

        assertTrue(logic.uiState.value.isSaving)
        assertEquals(1, collectionRepository.saved.size)
    }

    @Test
    fun onlyTheAuthorOwnsTheCollection() = runTest(dispatcher) {
        collectionRepository.collection.value = Resource.Success(collection(id = "7", user = user("u1")))
        screenRepository.currentUserId.value = "u2"
        val logic = createLogic()
        runCurrent()
        assertFalse(logic.uiState.value.isOwn)

        screenRepository.currentUserId.value = "u1"
        runCurrent()

        assertTrue(logic.uiState.value.isOwn)
    }

    @Test
    fun collectionWithoutAnAuthorIsNobodysOwn() = runTest(dispatcher) {
        collectionRepository.collection.value = Resource.Success(collection(id = "7"))
        val logic = createLogic()
        runCurrent()

        assertFalse(logic.uiState.value.isOwn)
    }

    @Test
    fun similarCollectionsAreAskedForOnlyOnTheirTab() = runTest(dispatcher) {
        val logic = createLogic()
        runCurrent()
        assertEquals(0, collectionRepository.relatedRequests)

        collectionRepository.related.value = Resource.Success(listOf(collection(id = "8")))
        logic.obtainUiEvent(CollectionContract.UiEvent.SelectTab(CollectionContract.Tab.Related))
        runCurrent()

        assertEquals(1, collectionRepository.relatedRequests)
        assertEquals(listOf("8"), logic.uiState.value.related.map { it.id })
    }

    @Test
    fun orientationIsAskedForAndClearedByTheSecondTap() = runTest(dispatcher) {
        val logic = createLogic()
        backgroundScope.launch { logic.photos.collect {} }
        runCurrent()

        logic.obtainUiEvent(CollectionContract.UiEvent.ToggleOrientation(PhotoOrientation.Portrait))
        runCurrent()
        logic.obtainUiEvent(CollectionContract.UiEvent.ToggleOrientation(PhotoOrientation.Portrait))
        runCurrent()

        assertEquals(listOf(null, PhotoOrientation.Portrait, null), collectionRepository.orientations)
    }

    @Test
    fun formOpensWithTheCollectionAndClosesWhenSaved() = runTest(dispatcher) {
        collectionRepository.collection.value = Resource.Success(collection(id = "7"))
        val logic = createLogic()
        runCurrent()

        logic.obtainUiEvent(CollectionContract.UiEvent.ShowEdit)
        assertEquals("Collection 7", logic.uiState.value.form?.title)
        logic.obtainUiEvent(CollectionContract.UiEvent.UpdateForm(Change.Description("Waves")))
        logic.obtainUiEvent(CollectionContract.UiEvent.SaveEdit)
        runCurrent()

        assertEquals(listOf(SavedCollection("Collection 7", "Waves", false)), collectionRepository.saved)
        assertNull(logic.uiState.value.form)
    }

    @Test
    fun deletedCollectionLeavesTheScreen() = runTest(dispatcher) {
        val logic = createLogic()
        val events = mutableListOf<CollectionNavigationEvent>()
        backgroundScope.launch { logic.navigateEvent.collectLatest { event -> events += event } }

        logic.obtainUiEvent(CollectionContract.UiEvent.ShowDelete)
        logic.obtainUiEvent(CollectionContract.UiEvent.Delete)
        runCurrent()

        assertEquals(listOf("7"), collectionRepository.deleted)
        assertFalse(logic.uiState.value.isVisibleDelete)
        assertEquals(listOf<CollectionNavigationEvent>(CollectionNavigationEvent.Close), events)
    }

    @Test
    fun failedRemovalKeepsTheScreenAndIsRepeatedFromTheSnackbar() = runTest(dispatcher) {
        collectionRepository.deleteAnswer = { Response.Error(FAILURE) }
        val logic = createLogic()
        val events = mutableListOf<CollectionNavigationEvent>()
        backgroundScope.launch { logic.navigateEvent.collectLatest { event -> events += event } }

        logic.obtainUiEvent(CollectionContract.UiEvent.Delete)
        val repeat = assertNotNull(notifierManager.awaitShown().onAction)
        runCurrent()
        assertTrue(events.isEmpty())
        assertFalse(logic.uiState.value.isDeleting)

        collectionRepository.deleteAnswer = null
        repeat()
        runCurrent()

        assertEquals(listOf<CollectionNavigationEvent>(CollectionNavigationEvent.Close), events)
    }

    @Test
    fun failedChangeKeepsTheFormAndIsRepeatedFromTheSnackbar() = runTest(dispatcher) {
        collectionRepository.saveAnswer = { Response.Error(FAILURE) }
        val logic = createLogic()
        runCurrent()
        logic.obtainUiEvent(CollectionContract.UiEvent.ShowEdit)
        logic.obtainUiEvent(CollectionContract.UiEvent.UpdateForm(Change.Title("Ocean")))

        logic.obtainUiEvent(CollectionContract.UiEvent.SaveEdit)
        val repeat = assertNotNull(notifierManager.awaitShown().onAction)
        runCurrent()
        assertEquals("Ocean", logic.uiState.value.form?.title)

        collectionRepository.saveAnswer = null
        repeat()
        runCurrent()

        assertEquals(listOf<String?>("Ocean", "Ocean"), collectionRepository.saved.map { it.title })
        assertNull(logic.uiState.value.form)
        assertEquals("Ocean", logic.uiState.value.collection?.title)
    }

    @Test
    fun failedCreationKeepsTheFormAndIsRepeatedFromTheSnackbar() = runTest(dispatcher) {
        collectionRepository.saveAnswer = { Response.Error(FAILURE) }
        val logic = createListLogic()
        logic.obtainUiEvent(CollectionsContract.UiEvent.ShowForm)
        logic.obtainUiEvent(CollectionsContract.UiEvent.UpdateForm(Change.Title("Ocean")))

        logic.obtainUiEvent(CollectionsContract.UiEvent.SaveForm)
        val repeat = assertNotNull(notifierManager.awaitShown().onAction)
        runCurrent()
        assertEquals("Ocean", logic.uiState.value.form?.title)

        collectionRepository.saveAnswer = null
        repeat()
        runCurrent()

        assertEquals(2, collectionRepository.saved.size)
        assertNull(logic.uiState.value.form)
    }

    @Test
    fun failedLoadIsShownUntilTheRetry() = runTest(dispatcher) {
        collectionRepository.collection.value = Resource.Error(FAILURE)
        val logic = createLogic()
        runCurrent()
        assertEquals(FAILURE, logic.uiState.value.error)

        collectionRepository.collection.value = null
        logic.obtainUiEvent(CollectionContract.UiEvent.Retry)
        runCurrent()

        assertNull(logic.uiState.value.error)
        assertEquals("Sea", logic.uiState.value.collection?.title)
    }

    @Test
    fun failedSimilarCollectionsAreAskedForAgain() = runTest(dispatcher) {
        collectionRepository.related.value = Resource.Error(FAILURE)
        val logic = createLogic()
        logic.obtainUiEvent(CollectionContract.UiEvent.SelectTab(CollectionContract.Tab.Related))
        runCurrent()
        assertEquals(FAILURE, logic.uiState.value.relatedError)

        logic.obtainUiEvent(CollectionContract.UiEvent.RetryRelated)
        runCurrent()

        assertEquals(2, collectionRepository.relatedRequests)
    }

    @Test
    fun photoCollectionAndAuthorOpenTheirScreens() = runTest(dispatcher) {
        val logic = createLogic()
        val events = mutableListOf<CollectionNavigationEvent>()
        backgroundScope.launch { logic.navigateEvent.collectLatest { event -> events += event } }
        runCurrent()

        val card = PhotoCardUi(id = "lake", imageUrl = "", lowImageUrl = "", aspectRatio = null, colorArgb = null)

        logic.obtainUiEvent(CollectionContract.UiEvent.OpenPhoto(card))
        runCurrent()
        logic.obtainUiEvent(CollectionContract.UiEvent.OpenCollection("9"))
        runCurrent()
        logic.obtainUiEvent(CollectionContract.UiEvent.OpenAuthor)
        runCurrent()

        assertEquals(
            listOf(
                CollectionNavigationEvent.OpenPhoto(card),
                CollectionNavigationEvent.OpenCollection("9"),
                CollectionNavigationEvent.OpenProfile("jane")
            ),
            events
        )
    }

    @Test
    fun failedRefreshOfPhotosIsRepeatedByTheListOnScreen() = runTest(dispatcher) {
        val logic = createLogic()

        logic.obtainUiEvent(CollectionContract.UiEvent.ListRefreshError(listKey = 1, error = FAILURE, hasItems = true))
        assertNotNull(notifierManager.awaitShown().onAction)()
        runCurrent()
        assertEquals(setOf(1L), logic.uiState.value.listRetries)

        logic.obtainUiEvent(CollectionContract.UiEvent.ListRefreshRetried(listKey = 1))
        assertTrue(logic.uiState.value.listRetries.isEmpty())
    }

    @Test
    fun failedRefreshOfCollectionsIsRepeatedByTheListOnScreen() = runTest(dispatcher) {
        val logic = createListLogic()

        logic.obtainUiEvent(CollectionsContract.UiEvent.ListRefreshError(listKey = 1, error = FAILURE, hasItems = true))
        assertNotNull(notifierManager.awaitShown().onAction)()
        runCurrent()
        assertEquals(setOf(1L), logic.uiState.value.listRetries)

        logic.obtainUiEvent(CollectionsContract.UiEvent.ListRefreshRetried(listKey = 1))
        assertTrue(logic.uiState.value.listRetries.isEmpty())
    }

    private fun createListLogic(): CollectionsLogic =
        CollectionsLogic(FakeCollectionsScreenRepository(collectionRepository)).apply { onCreate() }

    private fun createLogic(): CollectionLogic =
        CollectionLogic(args = CollectionArgs("7"), repository = screenRepository).apply { onCreate() }

    private companion object {
        val FAILURE = ResponseError(message = "down", code = 500)
    }
}