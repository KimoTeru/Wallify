package org.kimoteru.wallify.feature.collections.data

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.common.flow.mapDistinctBy
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.domain.repository.CollectionRepository
import org.kimoteru.wallify.core.domain.repository.UserRepository
import org.kimoteru.wallify.core.domain.repository.UserSettingsRepository
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.feature.collections.domain.CollectionScreenRepository
import org.koin.core.annotation.Factory

/** Joins the collection, the signed-in user and the settings for the screen of one collection. */
@Factory
internal class CollectionScreenRepositoryImpl(
    private val collectionRepository: CollectionRepository,
    userRepository: UserRepository,
    settingsRepository: UserSettingsRepository
) : CollectionScreenRepository {

    override val listImageQuality: Flow<ImageQuality> = settingsRepository.observe()
        .mapDistinctBy { settings -> settings.listImageQuality }

    override val currentUserId: Flow<String?> = userRepository.currentUser.mapDistinctBy { user -> user?.id }

    override fun getCollectionFlow(id: String): Flow<Resource<PhotoCollection>> =
        collectionRepository.getCollectionFlow(id)

    override fun getPhotosFlow(id: String, orientation: PhotoOrientation?): Flow<PagingData<Photo>> =
        collectionRepository.getCollectionPhotosFlow(id = id, orientation = orientation)

    override fun getRelatedCollectionsFlow(id: String): Flow<Resource<List<PhotoCollection>>> =
        collectionRepository.getRelatedCollectionsFlow(id)

    override suspend fun updateCollection(
        id: String,
        title: String,
        description: String,
        isPrivate: Boolean
    ): Response<PhotoCollection> = collectionRepository.updateCollection(id, title, description, isPrivate)

    override suspend fun deleteCollection(id: String): Response<Unit> = collectionRepository.deleteCollection(id)
}