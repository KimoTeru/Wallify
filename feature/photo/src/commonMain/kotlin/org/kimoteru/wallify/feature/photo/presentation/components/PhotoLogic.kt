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
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoArgs
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiEvent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiState
import org.koin.core.annotation.Factory
import org.koin.core.annotation.InjectedParam

/**
 * The photo and the collections load apart, so a failing extra never hides the photo. The download and the wallpaper
 * belong to the app: they go on when the screen is closed, and the root tells how they ended.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Factory
class PhotoLogic(
    @InjectedParam private val args: PhotoArgs,
    private val repository: PhotoScreenRepository,
    private val wallpaperLogic: WallpaperSetupLogic,
    private val editLogic: PhotoEditLogic,
    private val sharing: PhotoSharing,
    private val notifierManager: NotifierManager
) : BaseLogic<UiState, UiEvent, PhotoNavigationEvent>() {

    private val screenState =
        MutableStateFlow(UiState(canReveal = repository.canReveal, image = args.card?.toImageUi()))

    override val uiState: StateFlow<UiState> = combineState(
        coroutineScope,
        screenState,
        wallpaperLogic.uiState,
        editLogic.uiState,
        initialValue = screenState.value
    ) { screen, setup, edit ->
        screen.copy(wallpaper = setup.wallpaper, edit = edit)
    }

    /** A new value makes `flatMapLatest` drop the failed subscription and follow the photo again: the retry. */
    private val photoReloadKey = MutableStateFlow(0)

    /** Read only while the panel is on screen. */
    val collections: Flow<PagingData<PhotoCollection>> = repository.myCollections.cachedForScreen(coroutineScope)

    override fun onCreate() {
        coroutineScope.launch {
            launch {
                combine(repository.detailImageQuality, repository.listImageQuality, ::Pair)
                    .collect { (detail, listQuality) ->
                        updateImageQualities(detail, listQuality)
                    }
            }

            launch {
                photoReloadKey
                    .flatMapLatest { repository.getPhotoFlow(args.photoId) }
                    .collect { resource ->
                        when (resource) {
                            is Resource.Loading -> showLoading()
                            is Resource.Success -> showPhoto(resource.data)
                            is Resource.Error -> showLoadError(resource.error)
                        }
                    }
            }

            launch {
                repository.getDownloadFlow(args.photoId).collect { download ->
                    updateDownload(download)
                }
            }

            launch {
                repository.getWallpaperStageFlow(args.photoId).collect { stage ->
                    updateWallpaperStage(stage)
                }
            }

            launch { wallpaperLogic.followClock() }

            // Without the weight the panel has no line for it: a failure is not worth a message.
            launch {
                screenState
                    .mapNotNull { state -> state.photo }
                    .distinctUntilChangedBy { photo -> photo.urls.raw }
                    .collectLatest { photo ->
                        updateOriginalSize(repository.getOriginalSize(photo).getOrNull())
                    }
            }

            launch {
                repository.currentUserId.collect { userId ->
                    updateCurrentUserId(userId)
                }
            }
        }
    }

    override fun obtainUiEvent(event: UiEvent) {
        when (event) {
            is UiEvent.Retry -> photoReloadKey.update { it.inc() }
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

    private fun download() {
        val download = screenState.value.download

        when {
            download == null || download.status == DownloadStatus.Failed -> startDownload()
            download.isActive -> navigate(PhotoNavigationEvent.OpenDownloads)
            else -> showFile(download)
        }
    }

    private fun startDownload() {
        val photo = screenState.value.photo ?: return
        coroutineScope.launch { repository.download(photo) }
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

    private fun setWallpaper(placement: WallpaperPlacement) {
        screenState.value.photo?.let { photo -> repository.setWallpaper(photo, placement) }
    }

    private fun openLockScreenSettings() {
        coroutineScope.launch {
            repository.openLockScreenSettings()
                .onError { notifierManager.showShort(getString(Res.string.wallpaper_settings_failed)) }
        }
    }

    private fun share() {
        val photo = screenState.value.photo ?: return
        coroutineScope.launch { sharing.share(photo) }
    }

    private fun openSource() {
        screenState.value.photo?.htmlUrl?.let(intentNavigator::openUrl)
    }

    private fun navigateProfile() {
        screenState.value.photo?.user?.username?.let { name -> navigate(PhotoNavigationEvent.OpenProfile(name)) }
    }

    private fun toggleCollection(collectionId: String) {
        if (collectionId !in screenState.value.pendingCollectionIds) {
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
                    repository.removePhotoFromCollection(collectionId, args.photoId)
                } else {
                    repository.addPhotoToCollection(collectionId, args.photoId)
                }
            },
            onRetry = { toggleCollection(collectionId) }
        )

        removePendingCollection(collectionId)
    }

    private fun showEdit() {
        screenState.value.photo?.let(editLogic::show)
    }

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
            request = { repository.updatePhoto(args.photoId, changes) },
            onSuccess = { editLogic.hide() },
            onRetry = { saveEdit() }
        )

        editLogic.updateIsSaving(false)
    }

    private fun showLoading() {
        screenState.update { it.copy(isLoading = true, error = null) }
    }

    /** The error arrives only when nothing is saved, so it takes the whole screen. */
    private fun showLoadError(error: ResponseError) {
        screenState.update { it.copy(isLoading = false, error = error) }
    }

    private fun showPhoto(photo: Photo) {
        screenState.update { it.withPhoto(photo) }
    }

    private fun updateCurrentUserId(userId: String?) {
        screenState.update { it.copy(currentUserId = userId) }
    }

    private fun updateDownload(download: PhotoDownload?) {
        screenState.update { it.copy(download = download) }
    }

    private fun updateWallpaperStage(stage: WallpaperStage?) {
        screenState.update { it.copy(wallpaperStage = stage) }
    }

    private fun updateOriginalSize(bytes: Long?) {
        screenState.update { it.copy(originalSizeBytes = bytes) }
    }

    private fun addPendingCollection(id: String) {
        screenState.update { it.copy(pendingCollectionIds = it.pendingCollectionIds + id) }
    }

    private fun removePendingCollection(id: String) {
        screenState.update { it.copy(pendingCollectionIds = it.pendingCollectionIds - id) }
    }

    private fun updateImageQualities(detail: ImageQuality, listQuality: ImageQuality) {
        screenState.update { it.withImageQualities(detailQuality = detail, listQuality = listQuality) }
    }
}