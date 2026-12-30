package org.kimoteru.wallify.core.data.remote

import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.RandomPhotoQuery
import org.kimoteru.wallify.core.model.photo.UpdatePhotoParams

/** The requests about photos, answered in the models of the app. */
interface PhotoRemoteDataSource {

    /** A page of the feed. */
    suspend fun getPhotos(page: Int, size: Int): Response<List<Photo>>

    /** The full photo, with what lists do not send. */
    suspend fun getPhoto(id: String): Response<Photo>

    /** One random photo that fits [query]. */
    suspend fun getRandomPhoto(query: RandomPhotoQuery): Response<Photo>

    /** A set of [count] random photos that fit [query]. */
    suspend fun getRandomPhotos(count: Int, query: RandomPhotoQuery): Response<List<Photo>>

    /** Reports a download, as the backend requires, and gives the address of the file in [quality]. */
    suspend fun trackDownload(id: String, quality: ImageQuality): Response<String>

    /** Changes a photo of the signed-in user. */
    suspend fun updatePhoto(id: String, params: UpdatePhotoParams): Response<Photo>
}