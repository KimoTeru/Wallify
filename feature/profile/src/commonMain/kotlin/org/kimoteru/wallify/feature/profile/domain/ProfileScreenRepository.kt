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

interface ProfileScreenRepository {

    val listImageQuality: Flow<ImageQuality>

    /** `null` until loaded and while nobody is signed in. */
    val currentUser: StateFlow<User?>

    val uploadPageUrl: String

    /** The saved one first, then the answer of the backend. */
    fun getUserFlow(username: String): Flow<Resource<User>>

    fun getStatisticsFlow(username: String): Flow<Resource<Statistics>>

    /** A `null` [orientation] shows the photos of every orientation. */
    fun getPhotosFlow(
        username: String,
        order: UserPhotosOrder,
        orientation: PhotoOrientation?
    ): Flow<PagingData<Photo>>

    fun getCollectionsFlow(username: String): Flow<PagingData<PhotoCollection>>

    /** Makes not only the saved photos of [username] load again, but the profile and the statistics too. */
    suspend fun invalidatePhotos(username: String)

    suspend fun updateProfile(params: UpdateUserParams): Response<User>
}