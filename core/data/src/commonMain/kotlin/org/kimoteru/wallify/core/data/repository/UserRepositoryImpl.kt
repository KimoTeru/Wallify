package org.kimoteru.wallify.core.data.repository

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.data.session.SignedInUser
import org.kimoteru.wallify.core.domain.repository.UserRepository
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.UserPhotosOrder
import org.kimoteru.wallify.core.model.stats.Statistics
import org.kimoteru.wallify.core.model.user.UpdateUserParams
import org.kimoteru.wallify.core.model.user.User
import org.koin.core.annotation.Singleton

/**
 * [UserRepository] over its parts: the signed-in user ([SignedInUser]), the profiles ([UserProfiles]) and the lists
 * of any user ([UserLists]). Created with Koin, so the signed-in user follows the session from the start of the app,
 * before any screen asks.
 */
@Singleton(createdAtStart = true)
class UserRepositoryImpl(
    private val signedInUser: SignedInUser,
    private val profiles: UserProfiles,
    private val lists: UserLists
) : UserRepository {

    override val currentUser: StateFlow<User?> = signedInUser.currentUser

    override val currentUserLoadError: StateFlow<ResponseError?> = signedInUser.loadError

    override val uploadPageUrl: String = profiles.uploadPageUrl

    override fun retryCurrentUserLoad() = signedInUser.retryLoad()

    override fun clearCurrentUser() = signedInUser.clear()

    override suspend fun updateCurrentUser(params: UpdateUserParams): Response<User> = signedInUser.update(params)

    override fun getUserFlow(username: String): Flow<Resource<User>> = profiles.getUserFlow(username)

    override fun getUserStatisticsFlow(username: String, quantity: Int?): Flow<Resource<Statistics>> =
        profiles.getStatisticsFlow(username, quantity)

    override fun getUserPhotosFlow(
        username: String,
        order: UserPhotosOrder?,
        orientation: PhotoOrientation?
    ): Flow<PagingData<Photo>> = lists.getPhotosFlow(username, order, orientation)

    override suspend fun invalidateUserPhotos(username: String): Unit = lists.invalidatePhotos(username)

    override fun getUserCollectionsFlow(username: String): Flow<PagingData<PhotoCollection>> =
        lists.getCollectionsFlow(username)

    override fun getUserCollectionListFlow(username: String): Flow<Resource<List<PhotoCollection>>> =
        lists.getCollectionListFlow(username)
}