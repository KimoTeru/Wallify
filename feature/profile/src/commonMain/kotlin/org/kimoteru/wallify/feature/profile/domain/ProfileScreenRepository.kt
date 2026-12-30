package org.kimoteru.wallify.feature.profile.domain

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.UserPhotosOrder
import org.kimoteru.wallify.core.model.stats.Statistics
import org.kimoteru.wallify.core.model.user.UpdateUserParams
import org.kimoteru.wallify.core.model.user.User

/** Data of the profile screen: the shown user with their lists, the signed-in one and the change of their profile. */
interface ProfileScreenRepository {

    /** The picture quality the user has chosen for lists. */
    val listImageQuality: Flow<ImageQuality>

    /** The signed-in user; `null` until loaded and while nobody is signed in. */
    val currentUser: StateFlow<User?>

    /** The page of the photo service where photos are uploaded. */
    val uploadPageUrl: String

    /** The profile of [username]: the saved one first, then the answer of the backend. */
    fun getUserFlow(username: String): Flow<Resource<User>>

    /** The statistics of the photos of [username]. */
    fun getStatisticsFlow(username: String): Flow<Resource<Statistics>>

    /** The photos of [username]; a `null` [orientation] shows all of them. */
    fun getPhotosFlow(
        username: String,
        order: UserPhotosOrder,
        orientation: PhotoOrientation?
    ): Flow<PagingData<Photo>>

    /** The collections of [username]. */
    fun getCollectionsFlow(username: String): Flow<PagingData<PhotoCollection>>

    /** Makes the saved photos, profile and statistics of [username] load again. */
    suspend fun invalidatePhotos(username: String)

    /** Sends the changed fields of the signed-in user's profile. */
    suspend fun updateProfile(params: UpdateUserParams): Response<User>
}