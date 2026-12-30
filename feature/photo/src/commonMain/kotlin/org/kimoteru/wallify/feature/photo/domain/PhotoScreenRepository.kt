package org.kimoteru.wallify.feature.photo.domain

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.collection.CollectionPhotoChange
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.download.PhotoDownload
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.UpdatePhotoParams
import org.kimoteru.wallify.core.model.wallpaper.LockScreenWallpaper
import org.kimoteru.wallify.core.model.wallpaper.WallpaperPlacement
import org.kimoteru.wallify.core.model.wallpaper.WallpaperStage

interface PhotoScreenRepository {

    val canReveal: Boolean

    val lockScreen: LockScreenWallpaper

    /** Width / height of the screen a wallpaper fills. */
    val screenRatio: Float

    val detailImageQuality: Flow<ImageQuality>

    /** Quality of the lists: the image loaded there stands in while the detail one comes. */
    val listImageQuality: Flow<ImageQuality>

    val currentUserId: Flow<String?>

    /** Empty while nobody is signed in. */
    val myCollections: Flow<PagingData<PhotoCollection>>

    /** From the database, refreshed from the backend; collect again to retry. */
    fun getPhotoFlow(photoId: String): Flow<Resource<Photo>>

    /** In the quality chosen for files, `null` before the first download. */
    fun getDownloadFlow(photoId: String): Flow<PhotoDownload?>

    /** `null` while this photo is neither being set nor the last one set. */
    fun getWallpaperStageFlow(photoId: String): Flow<WallpaperStage?>

    suspend fun getOriginalSize(photo: Photo): Response<Long>

    suspend fun download(photo: Photo)

    suspend fun showDownload(downloadId: String): Response<Unit>

    suspend fun updatePhoto(photoId: String, params: UpdatePhotoParams): Response<Photo>

    suspend fun addPhotoToCollection(collectionId: String, photoId: String): Response<CollectionPhotoChange>

    suspend fun removePhotoFromCollection(collectionId: String, photoId: String): Response<CollectionPhotoChange>

    /** The top of the photo is even enough to open a place over it. */
    suspend fun hasCalmTop(photo: Photo): Boolean

    /** The work goes on after the screen is closed. */
    fun setWallpaper(photo: Photo, placement: WallpaperPlacement)

    suspend fun openLockScreenSettings(): Response<Unit>
}