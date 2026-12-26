package org.kimoteru.wallify.feature.photo.presentation.components

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.domain.usecase.settings.ObserveUserSettingsUseCase
import org.kimoteru.wallify.core.model.collection.CollectionPhotoChange
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoUrls
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.model.user.User
import org.kimoteru.wallify.core.platform.managers.intent.IntentNavigator
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiEvent
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

@OptIn(ExperimentalCoroutinesApi::class)
class PhotoLogicTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val dispatchers = FakeAppDispatchers(dispatcher)
    private val intentNavigator = FakeIntentNavigator()
    private val photoRepository = FakePhotoRepository()
    private val userRepository = FakeUserRepository()
    private val collectionRepository = FakeCollectionRepository()
    private val settingsRepository = FakeUserSettingsRepository()

    @BeforeTest
    fun startKoinWithFakes() {
        startKoin {
            modules(
                module {
                    single<AppDispatchers> { dispatchers }
                    single<IntentNavigator> { intentNavigator }
                }
            )
        }
    }

    @AfterTest
    fun stopKoinAfterTest() = stopKoin()

    @Test
    fun photoFromTheRepositoryIsShown() = runTest(dispatcher) {
        val logic = createLogic()

        photoRepository.photo.value = Resource.Success(photo(collectionIds = listOf(7)))

        val state = logic.uiState.value
        assertEquals("photo", state.photo?.id)
        assertEquals(setOf(7), state.memberCollectionIds)
        assertFalse(state.isLoading)
    }

    @Test
    fun failedLoadKeepsItsErrorUntilTheRetry() = runTest(dispatcher) {
        val error = ResponseError(message = "boom", code = 500)
        photoRepository.photo.value = Resource.Error(error)
        val logic = createLogic()
        assertEquals(error, logic.uiState.value.error)

        photoRepository.photo.value = Resource.Success(photo())
        logic.obtainUiEvent(UiEvent.Retry)

        assertNull(logic.uiState.value.error)
        assertEquals(2, photoRepository.photoRequests)
    }

    @Test
    fun collectionsAppearWhenTheUserIsReadAfterTheScreenOpened() = runTest(dispatcher) {
        userRepository.collections.value = Resource.Success(listOf(collection(id = 1)))
        val logic = createLogic()
        assertTrue(logic.uiState.value.collections.isEmpty())

        userRepository.currentUser.value = user()

        assertEquals(listOf(1), logic.uiState.value.collections.map { it.id })
    }

    @Test
    fun collectionsAreGoneWithTheUser() = runTest(dispatcher) {
        userRepository.collections.value = Resource.Success(listOf(collection(id = 1)))
        userRepository.currentUser.value = user()
        val logic = createLogic()

        userRepository.currentUser.value = null

        assertTrue(logic.uiState.value.collections.isEmpty())
    }

    @Test
    fun photoIsAddedToACollectionItIsNotIn() = runTest(dispatcher) {
        photoRepository.photo.value = Resource.Success(photo(collectionIds = listOf(7)))
        val logic = createLogic()

        logic.obtainUiEvent(UiEvent.ToggleCollection(collectionId = 1))
        logic.obtainUiEvent(UiEvent.ToggleCollection(collectionId = 7))

        assertEquals(listOf(1), collectionRepository.added)
        assertEquals(listOf(7), collectionRepository.removed)
    }

    @Test
    fun collectionIsPendingUntilTheAnswerAndIgnoresAnotherPress() = runTest(dispatcher) {
        val answer = CompletableDeferred<Response<CollectionPhotoChange>>()
        collectionRepository.response = { answer.await() }
        val logic = createLogic()

        logic.obtainUiEvent(UiEvent.ToggleCollection(collectionId = 1))
        logic.obtainUiEvent(UiEvent.ToggleCollection(collectionId = 1))

        assertEquals(setOf(1), logic.uiState.value.pendingCollectionIds)
        assertEquals(listOf(1), collectionRepository.added)

        answer.complete(Response.Success(CollectionPhotoChange(photo = photo(), collection = collection(id = 1))))

        assertTrue(logic.uiState.value.pendingCollectionIds.isEmpty())
    }

    @Test
    fun downloadOpensTheFileInTheChosenQuality() = runTest(dispatcher) {
        settingsRepository.settings.value = UserSettings(downloadImageQuality = ImageQuality.High)
        val logic = createLogic()

        logic.obtainUiEvent(UiEvent.Download)

        assertEquals(ImageQuality.High, photoRepository.downloadQuality)
        assertEquals(listOf("https://example.com/photo"), intentNavigator.openedUrls)
        assertFalse(logic.uiState.value.isDownloading)
    }

    @Test
    fun authorOpensTheirProfile() = runTest(dispatcher) {
        photoRepository.photo.value = Resource.Success(photo(user = user()))
        val logic = createLogic()
        val events = mutableListOf<PhotoNavigationEvent>()
        backgroundScope.launch { logic.navigateEvent.collectLatest { event -> events += event } }

        logic.obtainUiEvent(UiEvent.OpenAuthor)

        assertEquals(listOf<PhotoNavigationEvent>(PhotoNavigationEvent.OpenProfile("jane")), events)
    }

    private fun createLogic(): PhotoLogic = PhotoLogic(
        photoId = "photo",
        photoRepository = photoRepository,
        userRepository = userRepository,
        collectionRepository = collectionRepository,
        observeUserSettings = ObserveUserSettingsUseCase(settingsRepository, dispatchers)
    ).apply { onCreate() }
}

internal fun photo(collectionIds: List<Int> = emptyList(), user: User? = null): Photo = Photo(
    id = "photo",
    width = 300,
    height = 200,
    color = "#102030",
    blurHash = null,
    description = null,
    urls = PhotoUrls(raw = "raw", full = "full", regular = "regular", small = "small", thumb = "thumb"),
    htmlUrl = null,
    downloadLocation = null,
    location = null,
    tags = emptyList(),
    downloads = null,
    exif = null,
    currentUserCollectionIds = collectionIds,
    user = user
)

internal fun collection(id: Int): PhotoCollection = PhotoCollection(
    id = id,
    title = "Collection $id",
    description = null,
    totalPhotos = 0,
    isPrivate = false,
    coverPhoto = null,
    user = null
)

internal fun user(): User = User(
    id = "u1",
    username = "jane",
    name = "Jane Example",
    firstName = "Jane",
    lastName = null,
    bio = null,
    location = null,
    portfolioUrl = null,
    instagramUsername = null,
    email = null,
    totalPhotos = 0,
    totalCollections = 0,
    profileImage = null,
    profileUrl = null
)