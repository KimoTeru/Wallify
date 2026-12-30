package org.kimoteru.wallify.core.domain.repository

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.RandomPhotoQuery
import org.kimoteru.wallify.core.model.photo.UpdatePhotoParams

/** Photos of the backend: the feed, one photo, random ones, and the changes of the user's own. */
interface PhotoRepository {

    /** Editorial feed. */
    fun getPhotosFlow(): Flow<PagingData<Photo>>

    /**
     * The photo from the database, refreshed from the backend unless it was loaded a few minutes ago (`Resource` says
     * how: [Resource.Loading] while nothing is saved, [Resource.Error] if nothing is saved and the backend failed).
     * Collect it again to retry. A photo known only from a list is emitted first with the summary fields.
     */
    fun getPhotoFlow(id: String): Flow<Resource<Photo>>

    /** Every call asks the backend for a new photo and saves it. */
    suspend fun getRandomPhoto(query: RandomPhotoQuery = RandomPhotoQuery()): Response<Photo>

    /**
     * [count] is 1..30. With [forceRefresh] (a shuffle, a retry) every call asks the backend for a new set and saves
     * it; when the backend cannot answer (no connection, the request limit), the last saved set for the same request
     * comes instead of an error. Without it (opening the screen) a set saved a few minutes ago comes as it is.
     */
    suspend fun getRandomPhotos(
        count: Int,
        query: RandomPhotoQuery = RandomPhotoQuery(),
        forceRefresh: Boolean = true
    ): Response<List<Photo>>

    /**
     * Reports that the app downloads the photo; call it every time before the file is fetched.
     * Returns the URL of the file in [quality]. The downloads of the user go through [DownloadRepository].
     */
    suspend fun trackDownload(photoId: String, quality: ImageQuality): Response<String>

    /** Weight of the original file in bytes. The image server answers it, so the request limit is not spent. */
    suspend fun getOriginalSize(photo: Photo): Response<Long>

    /** Needs the user token with the photo write scope. */
    suspend fun updatePhoto(id: String, params: UpdatePhotoParams): Response<Photo>
}