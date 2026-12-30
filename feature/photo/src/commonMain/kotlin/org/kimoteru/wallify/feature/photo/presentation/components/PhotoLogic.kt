package org.kimoteru.wallify.feature.photo.presentation.components

import androidx.paging.PagingData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.kimoteru.wallify.core.common.flow.combineState
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.common.response.getOrNull
import org.kimoteru.wallify.core.common.response.onError
import org.kimoteru.wallify.core.model.collection.CollectionPhotoChange
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.download.DownloadStatus
import org.kimoteru.wallify.core.model.download.PhotoDownload
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.UpdatePhotoParams
import org.kimoteru.wallify.core.model.wallpaper.WallpaperPlacement
import org.kimoteru.wallify.core.model.wallpaper.WallpaperStage
import org.kimoteru.wallify.core.presentation.base.BaseLogic
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.NotifierManager
import org.kimoteru.wallify.core.presentation.errors.CollectionApiError
import org.kimoteru.wallify.core.presentation.errors.PhotoApiError
import org.kimoteru.wallify.core.presentation.paging.cachedForScreen
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.downloads_file_gone
import org.kimoteru.wallify.core.resources.generated.resources.wallpaper_settings_failed
import org.kimoteru.wallify.feature.photo.domain.PhotoScreenRepository
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiEvent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiState
import org.koin.core.annotation.Factory
import org.koin.core.annotation.InjectedParam

/**
 * Loads the whole photo and the signed-in user's collections independently, so a failing extra never hides the photo.
 * The download and the wallpaper belong to the app: they go on when the screen is closed, and the root tells how they
 * ended.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Factory
class PhotoLogic(
    @InjectedParam private val photoId: String,
    private val repository: PhotoScreenRepository,
    private val wallpaperLogic: WallpaperSetupLogic,
    private val editLogic: PhotoEditLogic,
    private val sharing: PhotoSharing,
    private val notifierManager: NotifierManager
) : BaseLogic<UiState, UiEvent, PhotoNavigationEvent>() {

    /** What this logic keeps itself; the wallpaper choice and the form are kept by their own logics. */
    private val screenState = MutableStateFlow(UiState(canReveal = repository.canReveal))

    override val uiState: StateFlow<UiState> = combineState(
        coroutineScope,
        screenState,
        wallpaperLogic.uiState,
        editLogic.uiState,
        initialValue = screenState.value
    ) { screen, setup, edit ->
        screen.copy(wallpaper = setup.wallpaper, edit = edit)
    }

    /** Every change follows the photo in the database again, and the backend is asked again (a retry). */
    private val photoReloadKey = MutableStateFlow(0)

    /** The collections of the signed-in user, read only while the panel is on screen. */
    val collections: Flow<PagingData<PhotoCollection>> = repository.myCollections.cachedForScreen(coroutineScope)

    override fun onCreate() {
        coroutineScope.launch {
            launch {
                combine(repository.detailImageQuality, repository.listImageQuality, ::Pair)
                    .collect { (detail, listQuality) -> updateImageQualities(detail, listQuality) }
            }

            launch {
                photoReloadKey
                    .flatMapLatest { repository.getPhotoFlow(photoId) }
                    .collect { resource ->
                        when (resource) {
                            is Resource.Loading -> showLoading()
                            is Resource.Success -> showPhoto(resource.data)
                            is Resource.Error -> showLoadError(resource.error)
                        }
                    }
            }

            launch { repository.getDownloadFlow(photoId).collect { download -> updateDownload(download) } }

            launch { repository.getWallpaperStageFlow(photoId).collect { stage -> updateWallpaperStage(stage) } }

            launch { wallpaperLogic.followClock() }

            // Without the weight the panel has no line for it: a failure is not worth a message.
            launch {
                screenState
                    .mapNotNull { state -> state.photo }
                    .distinctUntilChangedBy { photo -> photo.urls.raw }
                    .collectLatest { photo -> updateOriginalSize(repository.getOriginalSize(photo).getOrNull()) }
            }

            launch { repository.currentUserId.collect { userId -> updateCurrentUserId(userId) } }
        }
    }

    override fun obtainUiEvent(event: UiEvent) {
        when (event) {
            is UiEvent.Retry -> reloadPhoto()
            is UiEvent.Download -> download()
            is UiEvent.ShowWallpaper -> showWallpaper()
            is UiEvent.Wallpaper -> wallpaperLogic.obtainUiEvent(event.event)
            is UiEvent.SetWallpaper -> setWallpaper(event.placement)
            is UiEvent.OpenLockScreenSettings -> openLockScreenSettings()
            is UiEvent.Share -> share()
            is UiEvent.OpenSource -> openSource()
            is UiEvent.OpenAuthor -> navigateProfile()
            is UiEvent.OpenTag -> navigate(PhotoNavigationEvent.OpenSearch(event.tag))
            is UiEvent.ToggleCollection -> toggleCollection(event.collectionId)
            is UiEvent.ShowEdit -> showEdit()
            is UiEvent.Edit -> editLogic.obtainUiEvent(event.event)
            is UiEvent.SaveEdit -> saveEdit()
        }
    }

    /** "Try again": `flatMapLatest` drops the failed subscription and follows the photo again. */
    private fun reloadPhoto() {
        photoReloadKey.update { it.inc() }
    }

    /** The button follows the download: it starts it, then leads to the list, then shows the file. */
    private fun download() {
        val download = screenState.value.download

        when {
            download == null || download.status == DownloadStatus.Failed -> startDownload()
            download.isActive -> navigate(PhotoNavigationEvent.OpenDownloads)
            else -> showFile(download)
        }
    }

    /** Puts the shown photo into the downloads of the app. */
    private fun startDownload() {
        screenState.value.photo?.let { photo -> coroutineScope.launch { repository.download(photo) } }
    }

    /** The file may have been deleted; the button then offers the download again by itself. */
    private fun showFile(download: PhotoDownload) {
        coroutineScope.launch {
            repository.showDownload(download.id)
                .onError { notifierManager.showShort(getString(Res.string.downloads_file_gone)) }
        }
    }

    /** While this photo is being set there is nothing to choose: the button shows how far it is. */
    private fun showWallpaper() {
        val state = screenState.value
        val photo = state.photo
        val canChoose = state.wallpaperStage?.isRunning != true

        if (photo != null && canChoose) {
            wallpaperLogic.show(repository.lockScreen, repository.screenRatio)
            coroutineScope.launch { wallpaperLogic.updateHasRoomOver(repository.hasCalmTop(photo)) }
        }
    }

    /** Sets the photo as it was framed. */
    private fun setWallpaper(placement: WallpaperPlacement) {
        screenState.value.photo?.let { photo -> repository.setWallpaper(photo, placement) }
    }

    /** Leads to the page of the system where the lock screen is set. */
    private fun openLockScreenSettings() {
        coroutineScope.launch {
            repository.openLockScreenSettings()
                .onError { notifierManager.showShort(getString(Res.string.wallpaper_settings_failed)) }
        }
    }

    /** Gives the link of the shown photo away. */
    private fun share() {
        screenState.value.photo?.let { photo -> coroutineScope.launch { sharing.share(photo) } }
    }

    /** Opens the page of the photo on the site of the photo service. */
    private fun openSource() {
        screenState.value.photo?.htmlUrl?.let(intentNavigator::openUrl)
    }

    /** Opens the profile of the author. */
    private fun navigateProfile() {
        screenState.value.photo?.user?.username?.let { name -> navigate(PhotoNavigationEvent.OpenProfile(name)) }
    }

    /** Puts the photo into the collection or takes it out, one press at a time for each collection. */
    private fun toggleCollection(collectionId: String) {
        val isPending = collectionId in screenState.value.pendingCollectionIds

        if (!isPending) {
            coroutineScope.launch { changeCollection(collectionId) }
        }
    }

    /**
     * On success the repository writes the change into the database and the photo flow delivers it. The repeat is a
     * new press on the collection: it reads the membership again and shows the progress.
     */
    private suspend fun changeCollection(collectionId: String) {
        val isMember = collectionId in screenState.value.memberCollectionIds
        addPendingCollection(collectionId)

        handleResponse<CollectionPhotoChange, CollectionApiError>(
            request = {
                if (isMember) {
                    repository.removePhotoFromCollection(collectionId, photoId)
                } else {
                    repository.addPhotoToCollection(collectionId, photoId)
                }
            },
            onRetry = { toggleCollection(collectionId) }
        )

        removePendingCollection(collectionId)
    }

    /** Opens the form of an own photo. */
    private fun showEdit() {
        screenState.value.photo?.let(editLogic::show)
    }

    /** Sends what the form has changed. */
    private fun saveEdit() {
        val photo = screenState.value.photo ?: return
        val changes = editLogic.submit(photo)

        if (changes != null) {
            coroutineScope.launch { sendChanges(changes) }
        }
    }

    /**
     * The repository writes the answer into the database, and the photo flow brings it here. A failure keeps the form
     * open with what was typed.
     */
    private suspend fun sendChanges(changes: UpdatePhotoParams) {
        editLogic.updateIsSaving(true)

        handleResponse<Photo, PhotoApiError>(
            request = { repository.updatePhoto(photoId, changes) },
            onSuccess = { editLogic.hide() },
            onRetry = { saveEdit() }
        )

        editLogic.updateIsSaving(false)
    }

    /** The photo is asked for again: the failure of the last try is over. */
    private fun showLoading() = screenState.update { it.copy(isLoading = true, error = null) }

    /** Nothing is saved and the backend failed: the failure takes the screen. */
    private fun showLoadError(error: ResponseError) = screenState.update { it.copy(isLoading = false, error = error) }

    /** Draws the loaded photo. */
    private fun showPhoto(photo: Photo) = screenState.update { it.withPhoto(photo) }

    /** Keeps who is signed in, to tell an own photo apart. */
    private fun updateCurrentUserId(userId: String?) = screenState.update { it.copy(currentUserId = userId) }

    /** Keeps the download the button follows. */
    private fun updateDownload(download: PhotoDownload?) = screenState.update { it.copy(download = download) }

    /** Keeps the step of the wallpaper the button follows. */
    private fun updateWallpaperStage(stage: WallpaperStage?) = screenState.update { it.copy(wallpaperStage = stage) }

    /** Keeps the weight of the original file. */
    private fun updateOriginalSize(bytes: Long?) = screenState.update { it.copy(originalSizeBytes = bytes) }

    /** Marks a collection as being changed. */
    private fun addPendingCollection(id: String) =
        screenState.update { it.copy(pendingCollectionIds = it.pendingCollectionIds + id) }

    /** Takes the mark of a change off a collection. */
    private fun removePendingCollection(id: String) =
        screenState.update { it.copy(pendingCollectionIds = it.pendingCollectionIds - id) }

    /** Follows the qualities chosen in the settings. */
    private fun updateImageQualities(detail: ImageQuality, listQuality: ImageQuality) =
        screenState.update { it.withImageQualities(detailQuality = detail, listQuality = listQuality) }
}