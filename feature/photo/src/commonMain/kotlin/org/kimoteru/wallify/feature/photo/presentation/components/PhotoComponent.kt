package org.kimoteru.wallify.feature.photo.presentation.components

import androidx.paging.PagingData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.kimoteru.wallify.core.common.extensions.toArgbOrNull
import org.kimoteru.wallify.core.common.flow.mapDistinctBy
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.common.response.getOrNull
import org.kimoteru.wallify.core.common.response.onError
import org.kimoteru.wallify.core.domain.repository.CollectionRepository
import org.kimoteru.wallify.core.domain.repository.DownloadRepository
import org.kimoteru.wallify.core.domain.repository.PhotoRepository
import org.kimoteru.wallify.core.domain.repository.UserRepository
import org.kimoteru.wallify.core.domain.repository.WallpaperRepository
import org.kimoteru.wallify.core.domain.usecase.invoke
import org.kimoteru.wallify.core.domain.usecase.settings.ObserveUserSettingsUseCase
import org.kimoteru.wallify.core.model.collection.CollectionPhotoChange
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.download.DownloadStatus
import org.kimoteru.wallify.core.model.download.PhotoDownload
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.UpdatePhotoParams
import org.kimoteru.wallify.core.model.wallpaper.WallpaperStage
import org.kimoteru.wallify.core.platform.managers.clipboard.ClipboardManager
import org.kimoteru.wallify.core.platform.managers.share.ShareManager
import org.kimoteru.wallify.core.platform.time.DeviceClock
import org.kimoteru.wallify.core.presentation.base.BaseComponent
import org.kimoteru.wallify.core.presentation.base.BaseLogic
import org.kimoteru.wallify.core.presentation.base.BaseNavigationEvent
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.NotifierManager
import org.kimoteru.wallify.core.presentation.errors.CollectionApiError
import org.kimoteru.wallify.core.presentation.errors.PhotoApiError
import org.kimoteru.wallify.core.presentation.paging.cachedForScreen
import org.kimoteru.wallify.core.presentation.photo.aspectRatioOrNull
import org.kimoteru.wallify.core.presentation.photo.forQuality
import org.kimoteru.wallify.core.presentation.photo.forScreen
import org.kimoteru.wallify.core.presentation.photo.toAvatarUi
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.downloads_file_gone
import org.kimoteru.wallify.core.resources.generated.resources.photo_attribution
import org.kimoteru.wallify.core.resources.generated.resources.photo_link_copied
import org.kimoteru.wallify.core.resources.generated.resources.wallpaper_settings_failed
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.EditForm
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.PhotoImageUi
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiEvent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiState
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.WallpaperUi
import org.koin.core.annotation.Factory
import org.koin.core.annotation.InjectedParam

/** Proportions of a photo the backend sent no size for. */
private const val SQUARE_RATIO = 1f

/** What the photo screen asks of its component. */
interface PhotoComponent : BaseComponent<UiState, UiEvent> {
    /** The collections of the signed-in user, page by page: the panel puts the photo into them. */
    val collections: Flow<PagingData<PhotoCollection>>
}

/**
 * Loads the whole photo and the signed-in user's collections independently, so a failing extra never hides the photo.
 * The download and the wallpaper belong to the app ([DownloadRepository], [WallpaperRepository]): they go on when the
 * screen is closed, and the root tells how they ended.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Factory
class PhotoLogic(
    @InjectedParam private val photoId: String,
    private val photoRepository: PhotoRepository,
    private val downloadRepository: DownloadRepository,
    private val userRepository: UserRepository,
    private val collectionRepository: CollectionRepository,
    private val observeUserSettings: ObserveUserSettingsUseCase,
    private val wallpaperRepository: WallpaperRepository,
    private val deviceClock: DeviceClock,
    private val shareManager: ShareManager,
    private val clipboardManager: ClipboardManager,
    private val notifierManager: NotifierManager
) : BaseLogic<UiState, UiEvent, PhotoNavigationEvent>() {

    override val uiState: StateFlow<UiState>
        field = MutableStateFlow(UiState(canReveal = downloadRepository.canReveal))

    /** Every change follows the photo in the database again, and the backend is asked again (a retry). */
    private val photoReloadKey = MutableStateFlow(0)

    /**
     * The same paged list the profile shows, asked for only while the panel is on screen. The user may still be read
     * from the database when the screen opens (the app restored on a photo), so the list follows it.
     */
    val collections: Flow<PagingData<PhotoCollection>> = userRepository.currentUser
        .mapDistinctBy { user -> user?.username }
        .flatMapLatest { username ->
            if (username == null) {
                flowOf(PagingData.empty<PhotoCollection>())
            } else {
                userRepository.getUserCollectionsFlow(username)
            }
        }
        .cachedForScreen(coroutineScope)

    override fun onCreate() {
        coroutineScope.launch {
            launch {
                observeUserSettings()
                    .mapDistinctBy { settings -> settings.detailImageQuality to settings.listImageQuality }
                    .collect { (detailQuality, listQuality) -> updateImageQualities(detailQuality, listQuality) }
            }

            launch {
                photoReloadKey
                    .flatMapLatest { photoRepository.getPhotoFlow(photoId) }
                    .collect { resource ->
                        when (resource) {
                            is Resource.Loading -> showLoading()
                            is Resource.Success -> showPhoto(resource.data)
                            is Resource.Error -> showLoadError(resource.error)
                        }
                    }
            }

            // The same photo in another quality is another file, so the button follows the chosen one.
            launch {
                combine(
                    downloadRepository.downloads,
                    observeUserSettings().mapDistinctBy { settings -> settings.downloadImageQuality }
                ) { downloads, quality -> downloads.find { it.id == PhotoDownload.idOf(photoId, quality) } }
                    .distinctUntilChanged()
                    .collect { download -> updateDownload(download) }
            }

            launch {
                wallpaperRepository.change
                    .mapDistinctBy { change -> change?.takeIf { it.photo.id == photoId }?.stage }
                    .collect { stage -> updateWallpaperStage(stage) }
            }

            // The screens drawn over the photo show the real time, but only while they are seen.
            launch {
                uiState
                    .mapDistinctBy { state -> state.wallpaper != null }
                    .flatMapLatest { isOpen -> if (isOpen) deviceClock.minutes() else emptyFlow() }
                    .collect { time -> updateWallpaper(uiState.value.wallpaper?.copy(time = time)) }
            }

            // Without the weight the panel has no line for it: a failure is not worth a message.
            launch {
                uiState
                    .mapNotNull { state -> state.photo }
                    .distinctUntilChangedBy { photo -> photo.urls.raw }
                    .collectLatest { photo -> updateOriginalSize(photoRepository.getOriginalSize(photo).getOrNull()) }
            }

            launch {
                userRepository.currentUser
                    .mapDistinctBy { user -> user?.id }
                    .collect { userId -> updateCurrentUserId(userId) }
            }
        }
    }

    override fun obtainUiEvent(event: UiEvent) {
        when (event) {
            is UiEvent.Retry -> reloadPhoto()
            is UiEvent.Download -> download()
            is UiEvent.ShowWallpaper -> showWallpaper()
            is UiEvent.HideWallpaper -> updateWallpaper(null)
            is UiEvent.ChooseWallpaperTarget -> updateWallpaper(uiState.value.wallpaper?.copy(target = event.target))
            is UiEvent.ChangeSameFrame -> updateWallpaper(uiState.value.wallpaper?.copy(hasSameFrame = event.isSame))
            is UiEvent.SetWallpaper -> uiState.value.photo?.let { photo ->
                wallpaperRepository.set(photo, event.placement)
            }
            is UiEvent.OpenLockScreenSettings -> openLockScreenSettings()
            is UiEvent.Share -> share()
            is UiEvent.OpenSource -> uiState.value.photo?.htmlUrl?.let(intentNavigator::openUrl)
            is UiEvent.OpenAuthor -> uiState.value.photo?.user?.username?.let { username ->
                navigate(PhotoNavigationEvent.OpenProfile(username))
            }

            is UiEvent.OpenTag -> navigate(PhotoNavigationEvent.OpenSearch(event.tag))
            is UiEvent.ToggleCollection -> toggleCollection(event.collectionId)
            is UiEvent.ShowEdit -> updateEditForm(uiState.value.photo?.let(EditForm::of))
            is UiEvent.HideEdit -> updateEditForm(null)
            is UiEvent.ChangeEditField -> updateEditForm(uiState.value.editForm?.with(event.field, event.value))
            is UiEvent.SaveEdit -> saveEdit()
        }
    }

    /** "Try again": `flatMapLatest` drops the failed subscription and follows the photo again. */
    private fun reloadPhoto() {
        photoReloadKey.update { it.inc() }
    }

    /** The button follows the download: it starts it, then leads to the list, then shows the file. */
    private fun download() {
        val download = uiState.value.download

        when {
            download == null || download.status == DownloadStatus.Failed -> startDownload()
            download.isActive -> navigate(PhotoNavigationEvent.OpenDownloads)
            else -> showFile(download)
        }
    }

    private fun startDownload() {
        val photo = uiState.value.photo ?: return

        coroutineScope.launch {
            downloadRepository.start(photo, observeUserSettings().first().downloadImageQuality)
        }
    }

    /** The file may have been deleted; the button then offers the download again by itself. */
    private fun showFile(download: PhotoDownload) {
        coroutineScope.launch {
            val answer = if (downloadRepository.canReveal) {
                downloadRepository.reveal(download.id)
            } else {
                downloadRepository.open(download.id)
            }

            answer.onError { notifierManager.showShort(getString(Res.string.downloads_file_gone)) }
        }
    }

    /** While this photo is being set there is nothing to choose: the button shows how far it is. */
    private fun showWallpaper() {
        val state = uiState.value
        val photo = state.photo ?: return
        if (state.wallpaperStage != null && state.wallpaperStage != WallpaperStage.Done) return

        updateWallpaper(
            WallpaperUi(
                lockScreen = wallpaperRepository.lockScreen,
                screenRatio = wallpaperRepository.screenRatio,
                time = deviceClock.now()
            )
        )

        coroutineScope.launch {
            val hasCalmTop = wallpaperRepository.hasCalmTop(photo)
            updateWallpaper(uiState.value.wallpaper?.copy(hasRoomOver = hasCalmTop))
        }
    }

    private fun openLockScreenSettings() {
        coroutineScope.launch {
            wallpaperRepository.openLockScreenSettings()
                .onError { notifierManager.showShort(getString(Res.string.wallpaper_settings_failed)) }
        }
    }

    /** The link to the original picture itself. Without a share menu in the system it goes to the clipboard. */
    private fun share() {
        val photo = uiState.value.photo ?: return

        coroutineScope.launch {
            val title = getString(Res.string.photo_attribution, photo.user?.name.orEmpty())

            shareManager.shareLink(url = photo.urls.raw, title = title).onError {
                val copied = getString(Res.string.photo_link_copied)
                clipboardManager.copyText(photo.urls.raw) { notifierManager.showShort(copied) }
            }
        }
    }

    private fun toggleCollection(collectionId: String) {
        val state = uiState.value
        if (collectionId in state.pendingCollectionIds) return

        val isMember = collectionId in state.memberCollectionIds

        coroutineScope.launch {
            addPendingCollection(collectionId)

            // On success the repository writes the change into the database and the photo flow delivers it. The
            // repeat is a new press on the collection: it reads the membership again and shows the progress.
            handleResponse<CollectionPhotoChange, CollectionApiError>(
                request = {
                    if (isMember) {
                        collectionRepository.removePhotoFromCollection(collectionId, photoId)
                    } else {
                        collectionRepository.addPhotoToCollection(collectionId, photoId)
                    }
                },
                onRetry = { toggleCollection(collectionId) }
            )

            removePendingCollection(collectionId)
        }
    }

    /** A form without changes closes and costs no request. */
    private fun saveEdit() {
        val state = uiState.value
        val form = state.editForm ?: return
        val photo = state.photo ?: return
        if (state.isSaving || !form.isValid) return

        val changes = form.changesTo(photo)
        if (changes == UpdatePhotoParams()) {
            updateEditForm(null)
            return
        }

        coroutineScope.launch {
            updateIsSaving(true)

            // The repository writes the answer into the database, and the photo flow brings it here. A failure keeps
            // the form open with what was typed.
            handleResponse<Photo, PhotoApiError>(
                request = { photoRepository.updatePhoto(photoId, changes) },
                onSuccess = { updateEditForm(null) },
                onRetry = { saveEdit() }
            )

            updateIsSaving(false)
        }
    }

    /** The photo is asked for again: the failure of the last try is over. */
    private fun showLoading() {
        uiState.update { it.copy(isLoading = true, error = null) }
    }

    /** Nothing is saved and the backend failed: the failure takes the screen. */
    private fun showLoadError(error: ResponseError) {
        uiState.update { it.copy(isLoading = false, error = error) }
    }

    /**
     * The loaded photo also tells which collections of the user already hold it, and gives the screen its image and
     * the avatar of the author ready to draw.
     */
    private fun showPhoto(photo: Photo) {
        uiState.update {
            it.copy(
                photo = photo,
                image = photo.toImageUi(detailQuality = it.detailImageQuality, listQuality = it.listImageQuality),
                author = photo.user?.let { user -> user.toAvatarUi(imageUrl = user.profileImage?.medium) },
                isLoading = false,
                error = null,
                memberCollectionIds = photo.currentUserCollectionIds.toSet()
            )
        }
    }

    private fun updateCurrentUserId(userId: String?) {
        uiState.update { it.copy(currentUserId = userId) }
    }

    private fun updateEditForm(form: EditForm?) {
        uiState.update { it.copy(editForm = form) }
    }

    private fun updateIsSaving(isSaving: Boolean) {
        uiState.update { it.copy(isSaving = isSaving) }
    }

    private fun updateDownload(download: PhotoDownload?) {
        uiState.update { it.copy(download = download) }
    }

    private fun updateWallpaper(wallpaper: WallpaperUi?) {
        uiState.update { it.copy(wallpaper = wallpaper) }
    }

    private fun updateWallpaperStage(stage: WallpaperStage?) {
        uiState.update { it.copy(wallpaperStage = stage) }
    }

    private fun updateOriginalSize(bytes: Long?) {
        uiState.update { it.copy(originalSizeBytes = bytes) }
    }

    private fun addPendingCollection(collectionId: String) {
        uiState.update { it.copy(pendingCollectionIds = it.pendingCollectionIds + collectionId) }
    }

    private fun removePendingCollection(collectionId: String) {
        uiState.update { it.copy(pendingCollectionIds = it.pendingCollectionIds - collectionId) }
    }

    /**
     * Both qualities come from the settings together: the list one stands in while the detail one loads. The image
     * of a shown photo follows them.
     */
    private fun updateImageQualities(detailQuality: ImageQuality, listQuality: ImageQuality) {
        uiState.update {
            it.copy(
                detailImageQuality = detailQuality,
                listImageQuality = listQuality,
                image = it.photo?.toImageUi(detailQuality = detailQuality, listQuality = listQuality)
            )
        }
    }

    /** The image of the screen: its color, the small version, the chosen one and the one from the list. */
    private fun Photo.toImageUi(detailQuality: ImageQuality, listQuality: ImageQuality): PhotoImageUi = PhotoImageUi(
        photoId = id,
        lowUrl = urls.forQuality(ImageQuality.Low),
        highUrl = urls.forScreen(detailQuality),
        fullUrl = urls.full,
        placeholderKey = urls.forQuality(listQuality),
        colorArgb = color.toArgbOrNull(),
        aspectRatio = aspectRatioOrNull() ?: SQUARE_RATIO
    )
}

sealed interface PhotoNavigationEvent : BaseNavigationEvent {
    data class OpenProfile(val username: String) : PhotoNavigationEvent
    data class OpenSearch(val query: String) : PhotoNavigationEvent
    data object OpenDownloads : PhotoNavigationEvent
}