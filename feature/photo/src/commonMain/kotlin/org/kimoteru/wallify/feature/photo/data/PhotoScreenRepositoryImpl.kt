package org.kimoteru.wallify.feature.photo.data

import androidx.paging.PagingData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import org.kimoteru.wallify.core.common.flow.mapDistinctBy
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.domain.repository.CollectionRepository
import org.kimoteru.wallify.core.domain.repository.DownloadRepository
import org.kimoteru.wallify.core.domain.repository.PhotoRepository
import org.kimoteru.wallify.core.domain.repository.UserRepository
import org.kimoteru.wallify.core.domain.repository.UserSettingsRepository
import org.kimoteru.wallify.core.domain.repository.WallpaperRepository
import org.kimoteru.wallify.core.model.collection.CollectionPhotoChange
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.download.PhotoDownload
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.UpdatePhotoParams
import org.kimoteru.wallify.core.model.wallpaper.LockScreenWallpaper
import org.kimoteru.wallify.core.model.wallpaper.WallpaperPlacement
import org.kimoteru.wallify.core.model.wallpaper.WallpaperStage
import org.kimoteru.wallify.feature.photo.domain.PhotoScreenRepository
import org.koin.core.annotation.Factory

/** Joins the shared repositories for the photo screen by the choices in the settings and the signed-in user. */
@OptIn(ExperimentalCoroutinesApi::class)
@Factory
internal class PhotoScreenRepositoryImpl(
    private val photoRepository: PhotoRepository,
    private val downloadRepository: DownloadRepository,
    private val userRepository: UserRepository,
    private val collectionRepository: CollectionRepository,
    private val wallpaperRepository: WallpaperRepository,
    private val settingsRepository: UserSettingsRepository
) : PhotoScreenRepository {

    override val canReveal: Boolean
        get() = downloadRepository.canReveal

    override val lockScreen: LockScreenWallpaper
        get() = wallpaperRepository.lockScreen

    override val screenRatio: Float
        get() = wallpaperRepository.screenRatio

    override val detailImageQuality: Flow<ImageQuality> = settingsRepository.observe()
        .mapDistinctBy { settings -> settings.detailImageQuality }

    override val listImageQuality: Flow<ImageQuality> = settingsRepository.observe()
        .mapDistinctBy { settings -> settings.listImageQuality }

    override val currentUserId: Flow<String?> = userRepository.currentUser
        .mapDistinctBy { user -> user?.id }

    // The same paged list the profile shows. The user may still be read from the database when the screen opens (the
    // app restored on a photo), so the list follows it.
    override val myCollections: Flow<PagingData<PhotoCollection>> = userRepository.currentUser
        .mapDistinctBy { user -> user?.username }
        .flatMapLatest { username -> collectionsOf(username) }

    override fun getPhotoFlow(photoId: String): Flow<Resource<Photo>> = photoRepository.getPhotoFlow(photoId)

    // The same photo in another quality is another file, so the button follows the chosen one.
    override fun getDownloadFlow(photoId: String): Flow<PhotoDownload?> = combine(
        downloadRepository.downloads,
        settingsRepository.observe().mapDistinctBy { settings -> settings.downloadImageQuality }
    ) { downloads, quality -> downloads.find { it.id == PhotoDownload.idOf(photoId, quality) } }
        .distinctUntilChanged()

    override fun getWallpaperStageFlow(photoId: String): Flow<WallpaperStage?> = wallpaperRepository.change
        .mapDistinctBy { change -> change?.takeIf { it.photo.id == photoId }?.stage }

    override suspend fun getOriginalSize(photo: Photo): Response<Long> = photoRepository.getOriginalSize(photo)

    override suspend fun download(photo: Photo) {
        downloadRepository.start(photo, settingsRepository.observe().first().downloadImageQuality)
    }

    override suspend fun showDownload(downloadId: String): Response<Unit> = if (downloadRepository.canReveal) {
        downloadRepository.reveal(downloadId)
    } else {
        downloadRepository.open(downloadId)
    }

    override suspend fun updatePhoto(photoId: String, params: UpdatePhotoParams): Response<Photo> =
        photoRepository.updatePhoto(photoId, params)

    override suspend fun addPhotoToCollection(
        collectionId: String,
        photoId: String
    ): Response<CollectionPhotoChange> = collectionRepository.addPhotoToCollection(collectionId, photoId)

    override suspend fun removePhotoFromCollection(
        collectionId: String,
        photoId: String
    ): Response<CollectionPhotoChange> = collectionRepository.removePhotoFromCollection(collectionId, photoId)

    override suspend fun hasCalmTop(photo: Photo): Boolean = wallpaperRepository.hasCalmTop(photo)

    override fun setWallpaper(photo: Photo, placement: WallpaperPlacement) {
        wallpaperRepository.set(photo, placement)
    }

    override suspend fun openLockScreenSettings(): Response<Unit> = wallpaperRepository.openLockScreenSettings()

    /** The list of [username], an empty one while nobody is signed in. */
    private fun collectionsOf(username: String?): Flow<PagingData<PhotoCollection>> = if (username == null) {
        flowOf(PagingData.empty())
    } else {
        userRepository.getUserCollectionsFlow(username)
    }
}