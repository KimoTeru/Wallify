package org.kimoteru.wallify.feature.random.data

import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.common.flow.mapDistinctBy
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.domain.repository.PhotoRepository
import org.kimoteru.wallify.core.domain.repository.UserSettingsRepository
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.RandomPhotoQuery
import org.kimoteru.wallify.feature.random.domain.RandomScreenRepository
import org.koin.core.annotation.Factory

/** How many photos the screen shows at once: the most the shared repository gives. */
private const val RANDOM_PHOTOS_COUNT = 30

/** Takes the photos and the settings of the random screen from the shared repositories. */
@Factory
internal class RandomScreenRepositoryImpl(
    private val photoRepository: PhotoRepository,
    settingsRepository: UserSettingsRepository
) : RandomScreenRepository {

    override val listImageQuality: Flow<ImageQuality> = settingsRepository.observe()
        .mapDistinctBy { settings -> settings.listImageQuality }

    override suspend fun getRandomPhotos(query: RandomPhotoQuery, forceRefresh: Boolean): Response<List<Photo>> =
        photoRepository.getRandomPhotos(count = RANDOM_PHOTOS_COUNT, query = query, forceRefresh = forceRefresh)
}