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

/** Data of the photo screen: the photo, its download and wallpaper, the collections of the signed-in user. */
interface PhotoScreenRepository {

    /** The system can show a saved file in its folder. */
    val canReveal: Boolean

    /** What the system lets the app do with the lock screen. */
    val lockScreen: LockScreenWallpaper

    /** Width / height of the screen a wallpaper fills. */
    val screenRatio: Float

    /** Quality of the photo on the screen, as chosen in the settings. */
    val detailImageQuality: Flow<ImageQuality>

    /** Quality of the lists: the image loaded there stands in while the detail one comes. */
    val listImageQuality: Flow<ImageQuality>

    /** Who is signed in, to offer the edit of an own photo. */
    val currentUserId: Flow<String?>

    /** The collections the photo can be put into, page by page; empty while nobody is signed in. */
    val myCollections: Flow<PagingData<PhotoCollection>>

    /** The photo of the screen from the database, refreshed from the backend; collect again to retry. */
    fun getPhotoFlow(photoId: String): Flow<Resource<Photo>>

    /** The download of the photo in the quality chosen for files, `null` before the first one. */
    fun getDownloadFlow(photoId: String): Flow<PhotoDownload?>

    /** The step of putting this photo on the desktop, `null` while it is neither set nor the last one set. */
    fun getWallpaperStageFlow(photoId: String): Flow<WallpaperStage?>

    /** Weight of the original file, for the panel of details. */
    suspend fun getOriginalSize(photo: Photo): Response<Long>

    /** Starts the download in the quality the user has chosen for files. */
    suspend fun download(photo: Photo)

    /** Shows the saved file in its folder where the system can, opens it elsewhere. */
    suspend fun showDownload(downloadId: String): Response<Unit>

    /** Sends the changed fields of an own photo. */
    suspend fun updatePhoto(photoId: String, params: UpdatePhotoParams): Response<Photo>

    /** Puts the photo into a collection of the user. */
    suspend fun addPhotoToCollection(collectionId: String, photoId: String): Response<CollectionPhotoChange>

    /** Takes the photo out of a collection of the user. */
    suspend fun removePhotoFromCollection(collectionId: String, photoId: String): Response<CollectionPhotoChange>

    /** The top of the photo is even enough to open a place over it. */
    suspend fun hasCalmTop(photo: Photo): Boolean

    /** Puts the framed photo on the screens; the work goes on after the screen is closed. */
    fun setWallpaper(photo: Photo, placement: WallpaperPlacement)

    /** The page of the system where the user sets the lock screen himself. */
    suspend fun openLockScreenSettings(): Response<Unit>
}