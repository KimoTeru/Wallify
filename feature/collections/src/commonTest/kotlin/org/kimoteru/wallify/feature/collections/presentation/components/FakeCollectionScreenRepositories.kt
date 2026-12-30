package org.kimoteru.wallify.feature.collections.presentation.components

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.testing.fake.FakeCollectionRepository
import org.kimoteru.wallify.feature.collections.domain.CollectionScreenRepository
import org.kimoteru.wallify.feature.collections.domain.CollectionsScreenRepository

/** The data of the collections screen over the collections in memory. */
class FakeCollectionsScreenRepository(
    private val stored: FakeCollectionRepository
) : CollectionsScreenRepository {

    override val listImageQuality = MutableStateFlow(UserSettings.Default.listImageQuality)

    override val collections: Flow<PagingData<PhotoCollection>> = stored.getCollectionsFlow()

    override suspend fun createCollection(
        title: String,
        description: String?,
        isPrivate: Boolean
    ): Response<PhotoCollection> = stored.createCollection(title, description, isPrivate)
}

/** The data of the screen of a collection over the collections in memory; the test signs a user in. */
class FakeCollectionScreenRepository(
    private val stored: FakeCollectionRepository
) : CollectionScreenRepository {

    override val listImageQuality = MutableStateFlow(UserSettings.Default.listImageQuality)

    override val currentUserId = MutableStateFlow<String?>(null)

    override fun getCollectionFlow(id: String): Flow<Resource<PhotoCollection>> = stored.getCollectionFlow(id)

    override fun getPhotosFlow(id: String, orientation: PhotoOrientation?): Flow<PagingData<Photo>> =
        stored.getCollectionPhotosFlow(id, orientation)

    override fun getRelatedCollectionsFlow(id: String): Flow<Resource<List<PhotoCollection>>> =
        stored.getRelatedCollectionsFlow(id)

    override suspend fun updateCollection(
        id: String,
        title: String,
        description: String,
        isPrivate: Boolean
    ): Response<PhotoCollection> = stored.updateCollection(id, title, description, isPrivate)

    override suspend fun deleteCollection(id: String): Response<Unit> = stored.deleteCollection(id)
}