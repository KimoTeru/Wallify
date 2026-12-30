package org.kimoteru.wallify.feature.collections.data

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.common.flow.mapDistinctBy
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.domain.repository.CollectionRepository
import org.kimoteru.wallify.core.domain.repository.UserSettingsRepository
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.feature.collections.domain.CollectionsScreenRepository
import org.koin.core.annotation.Factory

@Factory
internal class CollectionsScreenRepositoryImpl(
    private val collectionRepository: CollectionRepository,
    settingsRepository: UserSettingsRepository
) : CollectionsScreenRepository {

    override val listImageQuality: Flow<ImageQuality> = settingsRepository.observe()
        .mapDistinctBy { settings -> settings.listImageQuality }

    override val collections: Flow<PagingData<PhotoCollection>> = collectionRepository.getCollectionsFlow()

    override suspend fun createCollection(
        title: String,
        description: String?,
        isPrivate: Boolean
    ): Response<PhotoCollection> = collectionRepository.createCollection(title, description, isPrivate)
}