package org.kimoteru.wallify.feature.profile.data

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import org.kimoteru.wallify.core.common.flow.mapDistinctBy
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.domain.repository.UserRepository
import org.kimoteru.wallify.core.domain.repository.UserSettingsRepository
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.UserPhotosOrder
import org.kimoteru.wallify.core.model.stats.Statistics
import org.kimoteru.wallify.core.model.user.UpdateUserParams
import org.kimoteru.wallify.core.model.user.User
import org.kimoteru.wallify.feature.profile.domain.ProfileScreenRepository
import org.koin.core.annotation.Factory

/** Takes the data of the profile screen from the shared repositories of users and settings. */
@Factory
internal class ProfileScreenRepositoryImpl(
    private val userRepository: UserRepository,
    settingsRepository: UserSettingsRepository
) : ProfileScreenRepository {

    override val listImageQuality: Flow<ImageQuality> = settingsRepository.observe()
        .mapDistinctBy { settings -> settings.listImageQuality }

    override val currentUser: StateFlow<User?> = userRepository.currentUser

    override val uploadPageUrl: String = userRepository.uploadPageUrl

    override fun getUserFlow(username: String): Flow<Resource<User>> = userRepository.getUserFlow(username)

    override fun getStatisticsFlow(username: String): Flow<Resource<Statistics>> =
        userRepository.getUserStatisticsFlow(username)

    override fun getPhotosFlow(
        username: String,
        order: UserPhotosOrder,
        orientation: PhotoOrientation?
    ): Flow<PagingData<Photo>> = userRepository.getUserPhotosFlow(username, order, orientation)

    override fun getCollectionsFlow(username: String): Flow<PagingData<PhotoCollection>> =
        userRepository.getUserCollectionsFlow(username)

    override suspend fun invalidatePhotos(username: String) = userRepository.invalidateUserPhotos(username)

    override suspend fun updateProfile(params: UpdateUserParams): Response<User> =
        userRepository.updateCurrentUser(params)
}