package org.kimoteru.wallify.feature.photo.presentation.components

import androidx.paging.PagingDataEvent
import androidx.paging.PagingDataPresenter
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.model.collection.CollectionPhotoChange
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.download.DownloadStatus
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.UpdatePhotoExif
import org.kimoteru.wallify.core.model.photo.UpdatePhotoLocation
import org.kimoteru.wallify.core.model.photo.UpdatePhotoParams
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.model.wallpaper.LockScreenWallpaper
import org.kimoteru.wallify.core.model.wallpaper.WallpaperChange
import org.kimoteru.wallify.core.model.wallpaper.WallpaperCrop
import org.kimoteru.wallify.core.model.wallpaper.WallpaperPlacement
import org.kimoteru.wallify.core.model.wallpaper.WallpaperScreen
import org.kimoteru.wallify.core.model.wallpaper.WallpaperStage
import org.kimoteru.wallify.core.platform.managers.intent.IntentNavigator
import org.kimoteru.wallify.core.platform.time.DeviceClock
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.NotifierManager
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.testing.data.collection
import org.kimoteru.wallify.core.testing.data.photo
import org.kimoteru.wallify.core.testing.data.user
import org.kimoteru.wallify.core.testing.fake.FakeAppDispatchers
import org.kimoteru.wallify.core.testing.fake.FakeClipboardManager
import org.kimoteru.wallify.core.testing.fake.FakeClockFormat
import org.kimoteru.wallify.core.testing.fake.FakeCollectionRepository
import org.kimoteru.wallify.core.testing.fake.FakeDownloadRepository
import org.kimoteru.wallify.core.testing.fake.FakeIntentNavigator
import org.kimoteru.wallify.core.testing.fake.FakeNotifierManager
import org.kimoteru.wallify.core.testing.fake.FakePhotoRepository
import org.kimoteru.wallify.core.testing.fake.FakeShareManager
import org.kimoteru.wallify.core.testing.fake.FakeTimeProvider
import org.kimoteru.wallify.core.testing.fake.FakeTimeZoneProvider
import org.kimoteru.wallify.core.testing.fake.FakeUserRepository
import org.kimoteru.wallify.core.testing.fake.FakeUserSettingsRepository
import org.kimoteru.wallify.core.testing.fake.FakeWallpaperRepository
import org.kimoteru.wallify.feature.photo.data.PhotoScreenRepositoryImpl
import org.kimoteru.wallify.feature.photo.presentation.components.PhotoEditContract.UiEvent as FormEvent
import org.kimoteru.wallify.feature.photo.presentation.components.WallpaperSetupContract.UiEvent as SetupEvent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoArgs
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.EditField
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiEvent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.WallpaperTargetUi
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

@OptIn(ExperimentalCoroutinesApi::class)
class PhotoLogicTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val dispatchers = FakeAppDispatchers(dispatcher)
    private val intentNavigator = FakeIntentNavigator()
    private val notifierManager = FakeNotifierManager()
    private val photoRepository = FakePhotoRepository(photos = listOf(photo()))

    private val ownCollections = MutableStateFlow<List<PhotoCollection>>(emptyList())
    private val userRepository = FakeUserRepository(savedCollections = ownCollections)
    private val collectionRepository = FakeCollectionRepository(
        collections = listOf(collection(id = "1"), collection(id = "7")),
        photos = listOf(photo())
    )
    private val settingsRepository = FakeUserSettingsRepository()
    private var wallpaperRepository = FakeWallpaperRepository()
    private val shareManager = FakeShareManager()
    private val clipboardManager = FakeClipboardManager()
    private val downloadRepository = FakeDownloadRepository()

    @BeforeTest
    fun startKoinWithFakes() {
        startKoin {
            modules(
                module {
                    single<AppDispatchers> { dispatchers }
                    single<IntentNavigator> { intentNavigator }
                    single<NotifierManager> { notifierManager }
                }
            )
        }
    }

    @AfterTest
    fun stopKoinAfterTest() = stopKoin()

    @Test
    fun photoFromTheRepositoryIsShown() = runTest(dispatcher) {
        val logic = createLogic()

        photoRepository.photo.value = Resource.Success(photo(collectionIds = listOf("7")))

        val state = logic.uiState.value
        assertEquals("photo", state.photo?.id)
        assertEquals(setOf("7"), state.memberCollectionIds)
        assertFalse(state.isLoading)
    }

    @Test
    fun pressedCardIsDrawnUntilThePhotoArrives() = runTest(dispatcher) {
        val card = PhotoCardUi(
            id = "photo",
            imageUrl = "card",
            lowImageUrl = "low",
            aspectRatio = 1f,
            colorArgb = null
        )
        val logic = createLogic(card = card)

        assertEquals("photo", logic.uiState.value.image?.photoId)
        assertEquals("card", logic.uiState.value.image?.highUrl)

        photoRepository.photo.value = Resource.Success(photo())

        assertEquals(photo().urls.full, logic.uiState.value.image?.fullUrl)
    }

    /** The size of a list card stretched over the window is blurred. */
    @Test
    fun photoOnTheScreenIsLargerThanInAList() = runTest(dispatcher) {
        photoRepository.photo.value = Resource.Success(photo())
        val logic = createLogic()

        val byQuality = listOf(ImageQuality.Low, ImageQuality.Medium, ImageQuality.High).map { quality ->
            settingsRepository.settings.value = UserSettings(detailImageQuality = quality)
            logic.uiState.value.image?.highUrl?.substringAfterLast('/')
        }

        assertEquals(listOf<String?>("small", "regular", "large"), byQuality)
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
        ownCollections.value = listOf(collection(id = "1", user = user()))
        val shown = shownCollections(createLogic())
        assertTrue(shown().isEmpty())

        userRepository.currentUser.value = user()

        assertEquals(listOf("1"), shown())
    }

    @Test
    fun collectionsAreGoneWithTheUser() = runTest(dispatcher) {
        ownCollections.value = listOf(collection(id = "1", user = user()))
        userRepository.currentUser.value = user()
        val shown = shownCollections(createLogic())

        userRepository.currentUser.value = null

        assertTrue(shown().isEmpty())
    }

    /** A presenter collects the pages the way Compose would. */
    private fun TestScope.shownCollections(logic: PhotoLogic): () -> List<String> {
        val presenter = object : PagingDataPresenter<PhotoCollection>(mainContext = dispatcher) {
            override suspend fun presentPagingDataEvent(event: PagingDataEvent<PhotoCollection>) = Unit
        }
        backgroundScope.launch { logic.collections.collectLatest { data -> presenter.collectFrom(data) } }

        return { presenter.snapshot().items.map { collection -> collection.id } }
    }

    @Test
    fun photoIsAddedToACollectionItIsNotIn() = runTest(dispatcher) {
        photoRepository.photo.value = Resource.Success(photo(collectionIds = listOf("7")))
        val logic = createLogic()

        logic.obtainUiEvent(UiEvent.ToggleCollection(collectionId = "1"))
        logic.obtainUiEvent(UiEvent.ToggleCollection(collectionId = "7"))

        assertEquals(listOf("1"), collectionRepository.added)
        assertEquals(listOf("7"), collectionRepository.removed)
    }

    @Test
    fun collectionIsPendingUntilTheAnswerAndIgnoresAnotherPress() = runTest(dispatcher) {
        val answer = CompletableDeferred<Response<CollectionPhotoChange>>()
        collectionRepository.response = { answer.await() }
        val logic = createLogic()

        logic.obtainUiEvent(UiEvent.ToggleCollection(collectionId = "1"))
        logic.obtainUiEvent(UiEvent.ToggleCollection(collectionId = "1"))

        assertEquals(setOf("1"), logic.uiState.value.pendingCollectionIds)
        assertEquals(listOf("1"), collectionRepository.added)

        answer.complete(Response.Success(CollectionPhotoChange(photo = photo(), collection = collection(id = "1"))))

        assertTrue(logic.uiState.value.pendingCollectionIds.isEmpty())
    }

    @Test
    fun downloadButtonStartsThenLeadsToTheListThenShowsTheFile() = runTest(dispatcher) {
        settingsRepository.settings.value = UserSettings(downloadImageQuality = ImageQuality.High)
        photoRepository.photo.value = Resource.Success(photo())
        val logic = createLogic()
        val navigation = mutableListOf<PhotoNavigationEvent>()
        backgroundScope.launch { logic.navigateEvent.collectLatest { event -> navigation += event } }

        logic.obtainUiEvent(UiEvent.Download)
        assertEquals("photo-High", logic.uiState.value.download?.id)
        assertTrue(navigation.isEmpty())

        logic.obtainUiEvent(UiEvent.Download)
        assertEquals(listOf<PhotoNavigationEvent>(PhotoNavigationEvent.OpenDownloads), navigation)
        assertEquals(1, downloadRepository.downloads.value.size)

        downloadRepository.change("photo-High") { copy(status = DownloadStatus.Done) }
        logic.obtainUiEvent(UiEvent.Download)
        assertEquals(listOf("photo-High"), downloadRepository.revealed)
        assertTrue(intentNavigator.openedUrls.isEmpty())
    }

    /** A phone has no way to the folder of a photo. */
    @Test
    fun savedPhotoIsOpenedWhereItsFolderCannotBeShown() = runTest(dispatcher) {
        downloadRepository.canReveal = false
        settingsRepository.settings.value = UserSettings(downloadImageQuality = ImageQuality.High)
        photoRepository.photo.value = Resource.Success(photo())
        val logic = createLogic()
        logic.obtainUiEvent(UiEvent.Download)
        downloadRepository.change("photo-High") { copy(status = DownloadStatus.Done) }

        logic.obtainUiEvent(UiEvent.Download)

        assertEquals(listOf("photo-High"), downloadRepository.opened)
        assertTrue(downloadRepository.revealed.isEmpty())
    }

    @Test
    fun downloadButtonFollowsTheChosenQuality() = runTest(dispatcher) {
        settingsRepository.settings.value = UserSettings(downloadImageQuality = ImageQuality.High)
        photoRepository.photo.value = Resource.Success(photo())
        val logic = createLogic()
        logic.obtainUiEvent(UiEvent.Download)

        settingsRepository.settings.value = UserSettings(downloadImageQuality = ImageQuality.Original)
        assertNull(logic.uiState.value.download)

        logic.obtainUiEvent(UiEvent.Download)
        assertEquals(listOf("photo-Original", "photo-High"), downloadRepository.downloads.value.map { it.id })
    }

    @Test
    fun failedDownloadStartsAgainAndAGoneFileIsTold() = runTest(dispatcher) {
        photoRepository.photo.value = Resource.Success(photo())
        val logic = createLogic()
        logic.obtainUiEvent(UiEvent.Download)
        val id = assertNotNull(logic.uiState.value.download).id

        downloadRepository.change(id) { copy(status = DownloadStatus.Failed) }
        logic.obtainUiEvent(UiEvent.Download)
        assertEquals(DownloadStatus.Waiting, logic.uiState.value.download?.status)

        downloadRepository.change(id) { copy(status = DownloadStatus.Done) }
        downloadRepository.hasLostFiles = true
        logic.obtainUiEvent(UiEvent.Download)
        notifierManager.awaitShown()
    }

    @Test
    fun buttonFollowsEveryStageOfTheWallpaperOfThisPhotoOnly() = runTest(dispatcher) {
        photoRepository.photo.value = Resource.Success(photo())
        val logic = createLogic()
        assertNull(logic.uiState.value.wallpaperStage)

        logic.obtainUiEvent(UiEvent.ShowWallpaper)
        logic.obtainUiEvent(UiEvent.SetWallpaper(OnLock))
        logic.obtainUiEvent(HideSetup)
        assertEquals(listOf("photo"), wallpaperRepository.requested)

        listOf(WallpaperStage.Downloading(0.5f), WallpaperStage.Applying, WallpaperStage.Done).forEach { stage ->
            wallpaperRepository.change.value = WallpaperChange(photo = photo(), stage = stage)
            assertEquals(stage, logic.uiState.value.wallpaperStage)
        }

        wallpaperRepository.set(photo(id = "other"), OnLock)
        assertNull(logic.uiState.value.wallpaperStage)
    }

    @Test
    fun framedPartGoesToTheChosenScreens() = runTest(dispatcher) {
        photoRepository.photo.value = Resource.Success(photo())
        val logic = createLogic()

        logic.obtainUiEvent(UiEvent.ShowWallpaper)
        assertEquals(WallpaperTargetUi.Both, logic.uiState.value.wallpaper?.target)

        logic.obtainUiEvent(UiEvent.Wallpaper(SetupEvent.UpdateIsSameFrame(isSame = false)))
        assertEquals(false, logic.uiState.value.wallpaper?.hasSameFrame)

        logic.obtainUiEvent(UiEvent.Wallpaper(SetupEvent.UpdateTarget(WallpaperTargetUi.Lock)))
        logic.obtainUiEvent(UiEvent.SetWallpaper(OnLock))
        logic.obtainUiEvent(HideSetup)
        assertEquals(
            listOf(OnLock),
            wallpaperRepository.placements
        )
        assertNull(logic.uiState.value.wallpaper)
    }

    @Test
    fun placeOpensOnlyOverAPhotoWithAnEvenTop() = runTest(dispatcher) {
        photoRepository.photo.value = Resource.Success(photo())
        val logic = createLogic()

        listOf(true, false).forEach { isCalm ->
            wallpaperRepository.isCalmTop = isCalm
            logic.obtainUiEvent(UiEvent.ShowWallpaper)
            dispatcher.scheduler.runCurrent()
            assertEquals(isCalm, logic.uiState.value.wallpaper?.hasRoomOver)
            logic.obtainUiEvent(HideSetup)
        }
    }

    @Test
    fun clockOnTheScreensGoesWhileTheyAreSeen() = runTest(dispatcher) {
        photoRepository.photo.value = Resource.Success(photo())
        val logic = createLogic()

        logic.obtainUiEvent(UiEvent.ShowWallpaper)
        assertEquals(0, logic.uiState.value.wallpaper?.time?.minute)

        time.now += MINUTE_MILLIS
        dispatcher.scheduler.advanceTimeBy(MINUTE_MILLIS + 1)
        assertEquals(1, logic.uiState.value.wallpaper?.time?.minute)
        logic.obtainUiEvent(HideSetup)
    }

    @Test
    fun wallpaperBeingSetIsNotChosenAgain() = runTest(dispatcher) {
        photoRepository.photo.value = Resource.Success(photo())
        val logic = createLogic()

        wallpaperRepository.change.value = WallpaperChange(photo = photo(), stage = WallpaperStage.Applying)
        logic.obtainUiEvent(UiEvent.ShowWallpaper)
        assertNull(logic.uiState.value.wallpaper)

        wallpaperRepository.change.value = WallpaperChange(photo = photo(), stage = WallpaperStage.Done)
        logic.obtainUiEvent(UiEvent.ShowWallpaper)
        assertNotNull(logic.uiState.value.wallpaper)
        logic.obtainUiEvent(HideSetup)
    }

    @Test
    fun lockScreenOfTheSystemIsLeftToItsSettings() = runTest(dispatcher) {
        wallpaperRepository = FakeWallpaperRepository(lockScreen = LockScreenWallpaper.InSettings)
        photoRepository.photo.value = Resource.Success(photo())
        val logic = createLogic()

        logic.obtainUiEvent(UiEvent.ShowWallpaper)
        assertEquals(WallpaperTargetUi.Home, logic.uiState.value.wallpaper?.target)

        logic.obtainUiEvent(UiEvent.OpenLockScreenSettings)
        assertEquals(1, wallpaperRepository.settingsOpened)
        // The clock of the open setup would keep the virtual time running for ever.
        logic.obtainUiEvent(HideSetup)

        wallpaperRepository.settingsFailure = ResponseError(message = "no such page")
        logic.obtainUiEvent(UiEvent.OpenLockScreenSettings)
        notifierManager.awaitShown()
    }

    @Test
    fun linkToTheOriginalIsSharedByTheMenuOfTheSystem() = runTest(dispatcher) {
        photoRepository.photo.value = Resource.Success(photo())
        val logic = createLogic()

        logic.obtainUiEvent(UiEvent.Share)

        assertEquals(listOf(photo().urls.raw), shareManager.sharedUrls.first { it.isNotEmpty() })
        assertTrue(clipboardManager.copiedTexts.isEmpty())
    }

    @Test
    fun linkIsCopiedWhereTheSystemHasNoShareMenu() = runTest(dispatcher) {
        shareManager.failure = FAILURE
        photoRepository.photo.value = Resource.Success(photo())
        val logic = createLogic()

        logic.obtainUiEvent(UiEvent.Share)
        notifierManager.awaitShown()

        assertEquals(listOf(photo().urls.raw), clipboardManager.copiedTexts)
    }

    @Test
    fun weightIsAskedForOncePerPhotoAndMayBeUnknown() = runTest(dispatcher) {
        photoRepository.photo.value = Resource.Success(photo())
        val logic = createLogic()
        assertEquals(4_600_000L, logic.uiState.value.originalSizeBytes)

        photoRepository.photo.value = Resource.Success(photo(description = "Changed"))
        assertEquals(1, photoRepository.sizeRequests.size)

        photoRepository.originalSize = Response.Error(FAILURE)
        photoRepository.photo.value = Resource.Success(photo(id = "other"))
        assertNull(logic.uiState.value.originalSizeBytes)
        assertTrue(notifierManager.shown.value.isEmpty())
    }

    @Test
    fun failedChangeOfACollectionIsRepeatedFromTheSnackbar() = runTest(dispatcher) {
        collectionRepository.response = { Response.Error(FAILURE) }
        val logic = createLogic()

        logic.obtainUiEvent(UiEvent.ToggleCollection(collectionId = "1"))
        val repeat = assertNotNull(notifierManager.awaitShown().onAction)
        logic.uiState.first { state -> state.pendingCollectionIds.isEmpty() }
        collectionRepository.response = null
        repeat()

        assertEquals(listOf("1", "1"), collectionRepository.added)
    }

    @Test
    fun failedEditKeepsTheFormAndIsRepeatedWithItsLastText() = runTest(dispatcher) {
        photoRepository.photo.value = Resource.Success(photo(user = user()))
        photoRepository.updateAnswer = { Response.Error(FAILURE) }
        val logic = createLogic()
        logic.obtainUiEvent(UiEvent.ShowEdit)
        logic.obtainUiEvent(typed(EditField.Location, "Oslo"))

        logic.obtainUiEvent(UiEvent.SaveEdit)
        val repeat = assertNotNull(notifierManager.awaitShown().onAction)
        logic.uiState.first { state -> !state.edit.isSaving }
        logic.obtainUiEvent(typed(EditField.Location, "Bergen"))
        photoRepository.updateAnswer = null
        repeat()

        assertEquals(listOf("Oslo", "Bergen"), photoRepository.updates.map { it.location?.name })
        assertNull(logic.uiState.value.edit.form)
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

    @Test
    fun onlyTheAuthorMayChangeThePhoto() = runTest(dispatcher) {
        photoRepository.photo.value = Resource.Success(photo(user = user()))
        val logic = createLogic()
        assertFalse(logic.uiState.value.isOwn)

        userRepository.currentUser.value = user()

        assertTrue(logic.uiState.value.isOwn)
    }

    @Test
    fun onlyChangedFieldsOfThePhotoAreSavedAndTheFormCloses() = runTest(dispatcher) {
        photoRepository.photo.value = Resource.Success(photo(user = user()))
        val logic = createLogic()

        logic.obtainUiEvent(UiEvent.ShowEdit)
        logic.obtainUiEvent(typed(EditField.Location, " Oslo "))
        logic.obtainUiEvent(typed(EditField.Iso, "200"))
        logic.obtainUiEvent(UiEvent.SaveEdit)

        assertEquals(
            listOf(
                UpdatePhotoParams(
                    location = UpdatePhotoLocation(name = "Oslo"),
                    exif = UpdatePhotoExif(isoSpeedRatings = 200)
                )
            ),
            photoRepository.updates
        )
        assertNull(logic.uiState.value.edit.form)
        assertFalse(logic.uiState.value.edit.isSaving)
    }

    @Test
    fun formWithoutChangesClosesWithoutARequest() = runTest(dispatcher) {
        photoRepository.photo.value = Resource.Success(photo(user = user()))
        val logic = createLogic()

        logic.obtainUiEvent(UiEvent.ShowEdit)
        logic.obtainUiEvent(UiEvent.SaveEdit)

        assertTrue(photoRepository.updates.isEmpty())
        assertNull(logic.uiState.value.edit.form)
    }

    @Test
    fun sensitivityThatIsNotANumberIsNotSaved() = runTest(dispatcher) {
        photoRepository.photo.value = Resource.Success(photo(user = user()))
        val logic = createLogic()

        logic.obtainUiEvent(UiEvent.ShowEdit)
        logic.obtainUiEvent(typed(EditField.Iso, "fast"))
        logic.obtainUiEvent(UiEvent.SaveEdit)

        assertTrue(photoRepository.updates.isEmpty())
        assertEquals("fast", logic.uiState.value.edit.form?.get(EditField.Iso))
    }

    @Test
    fun tagOpensItsSearch() = runTest(dispatcher) {
        val logic = createLogic()
        val events = mutableListOf<PhotoNavigationEvent>()
        backgroundScope.launch { logic.navigateEvent.collectLatest { event -> events += event } }

        logic.obtainUiEvent(UiEvent.OpenTag("lake"))

        assertEquals(listOf<PhotoNavigationEvent>(PhotoNavigationEvent.OpenSearch("lake")), events)
    }

    private val time = FakeTimeProvider()

    private fun typed(field: EditField, value: String) = UiEvent.Edit(FormEvent.UpdateField(field, value))

    private fun createLogic(card: PhotoCardUi? = null): PhotoLogic = PhotoLogic(
        args = PhotoArgs("photo", card),
        repository = PhotoScreenRepositoryImpl(
            photoRepository = photoRepository,
            downloadRepository = downloadRepository,
            userRepository = userRepository,
            collectionRepository = collectionRepository,
            wallpaperRepository = wallpaperRepository,
            settingsRepository = settingsRepository
        ),
        wallpaperLogic = WallpaperSetupLogic(DeviceClock(time, FakeTimeZoneProvider(), FakeClockFormat())),
        editLogic = PhotoEditLogic(),
        sharing = PhotoSharing(shareManager, clipboardManager, notifierManager),
        notifierManager = notifierManager
    ).apply { onCreate() }

    private companion object {
        const val MINUTE_MILLIS = 60_000L
        val HideSetup = UiEvent.Wallpaper(SetupEvent.Hide)
        val OnLock = WallpaperPlacement(
            mapOf(WallpaperScreen.Lock to WallpaperCrop(left = 0.25f, top = 0f, right = 0.5f, bottom = 1f)),
            screenRatio = 0.5f
        )

        val FAILURE = ResponseError(message = "down", code = 500)
    }
}