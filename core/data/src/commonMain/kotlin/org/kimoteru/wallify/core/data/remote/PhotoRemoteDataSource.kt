package org.kimoteru.wallify.core.data.remote

import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.RandomPhotoQuery
import org.kimoteru.wallify.core.model.photo.UpdatePhotoParams

interface PhotoRemoteDataSource {

    suspend fun getPhotos(page: Int, size: Int): Response<List<Photo>>

    suspend fun getPhoto(id: String): Response<Photo>

    suspend fun getRandomPhoto(query: RandomPhotoQuery): Response<Photo>

    suspend fun getRandomPhotos(count: Int, query: RandomPhotoQuery): Response<List<Photo>>

    /** The backend requires every download to be reported; the answer is the address of the file. */
    suspend fun trackDownload(id: String, quality: ImageQuality): Response<String>

    suspend fun updatePhoto(id: String, params: UpdatePhotoParams): Response<Photo>
}