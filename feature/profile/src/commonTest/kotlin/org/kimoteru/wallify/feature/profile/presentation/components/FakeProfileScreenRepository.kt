package org.kimoteru.wallify.feature.profile.presentation.components

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.UserPhotosOrder
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.model.stats.Statistics
import org.kimoteru.wallify.core.model.user.UpdateUserParams
import org.kimoteru.wallify.core.model.user.User
import org.kimoteru.wallify.core.testing.fake.FakeUserRepository
import org.kimoteru.wallify.feature.profile.domain.ProfileScreenRepository

/** The data of the profile screen over the users in memory; the test reads what [users] was asked. */
class FakeProfileScreenRepository(
    private val users: FakeUserRepository
) : ProfileScreenRepository {

    override val listImageQuality = MutableStateFlow(UserSettings.Default.listImageQuality)

    override val currentUser = users.currentUser

    override val uploadPageUrl = users.uploadPageUrl

    override fun getUserFlow(username: String): Flow<Resource<User>> = users.getUserFlow(username)

    override fun getStatisticsFlow(username: String): Flow<Resource<Statistics>> =
        users.getUserStatisticsFlow(username)

    override fun getPhotosFlow(
        username: String,
        order: UserPhotosOrder,
        orientation: PhotoOrientation?
    ): Flow<PagingData<Photo>> = users.getUserPhotosFlow(username, order, orientation)

    override fun getCollectionsFlow(username: String): Flow<PagingData<PhotoCollection>> =
        users.getUserCollectionsFlow(username)

    override suspend fun invalidatePhotos(username: String) = users.invalidateUserPhotos(username)

    override suspend fun updateProfile(params: UpdateUserParams): Response<User> = users.updateCurrentUser(params)
}