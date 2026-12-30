package org.kimoteru.wallify.core.data.remote

import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.UserPhotosOrder
import org.kimoteru.wallify.core.model.stats.Statistics
import org.kimoteru.wallify.core.model.user.UpdateUserParams
import org.kimoteru.wallify.core.model.user.User

/** The requests about users, answered in the models of the app. */
interface UserRemoteDataSource {

    /** The user the token belongs to. */
    suspend fun getCurrentUser(): Response<User>

    /** Changes the profile of the signed-in user. */
    suspend fun updateCurrentUser(params: UpdateUserParams): Response<User>

    /** The page of the site where a photo is uploaded: the API cannot upload. */
    val uploadPageUrl: String

    /** The profile of [username]. */
    suspend fun getUser(username: String): Response<User>

    /** A page of the photos of [username]. */
    suspend fun getUserPhotos(
        username: String,
        page: Int,
        size: Int,
        order: UserPhotosOrder?,
        orientation: PhotoOrientation?
    ): Response<List<Photo>>

    /** A page of the collections of [username]. */
    suspend fun getUserCollections(username: String, page: Int, size: Int): Response<List<PhotoCollection>>

    /** Views and downloads of the photos of [username] for the last [quantity] days. */
    suspend fun getUserStatistics(username: String, quantity: Int?): Response<Statistics>
}