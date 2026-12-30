package org.kimoteru.wallify.core.data.repository

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.common.paging.DEFAULT_PAGE_SIZE
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.onSuccess
import org.kimoteru.wallify.core.data.cache.BackendCache
import org.kimoteru.wallify.core.data.cache.CacheEntry
import org.kimoteru.wallify.core.data.cache.CacheTtl
import org.kimoteru.wallify.core.data.cache.ItemKeys
import org.kimoteru.wallify.core.data.cache.ItemSource
import org.kimoteru.wallify.core.data.cache.ListKeys
import org.kimoteru.wallify.core.data.cache.ListSource
import org.kimoteru.wallify.core.data.cache.LoadPolicy
import org.kimoteru.wallify.core.data.cache.collectionRows
import org.kimoteru.wallify.core.data.cache.pager
import org.kimoteru.wallify.core.data.cache.photoRows
import org.kimoteru.wallify.core.data.cache.refreshableFlow
import org.kimoteru.wallify.core.data.cache.refreshableListFlow
import org.kimoteru.wallify.core.data.remote.CollectionRemoteDataSource
import org.kimoteru.wallify.core.data.session.AccountChanges
import org.kimoteru.wallify.core.database.dao.CollectionDao
import org.kimoteru.wallify.core.database.dao.PhotoDao
import org.kimoteru.wallify.core.database.entity.toDomain
import org.kimoteru.wallify.core.domain.repository.CollectionRepository
import org.kimoteru.wallify.core.model.collection.CollectionPhotoChange
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.PhotosOrder
import org.koin.core.annotation.Singleton

/** [CollectionRepository] over the cache; its changes are [AccountChanges] of the signed-in account. */
@Singleton
class CollectionRepositoryImpl(
    private val collectionRemoteDataSource: CollectionRemoteDataSource,
    private val collectionDao: CollectionDao,
    private val photoDao: PhotoDao,
    private val cache: BackendCache,
    private val changes: AccountChanges
) : CollectionRepository {

    override fun getCollectionsFlow(): Flow<PagingData<PhotoCollection>> = cache.pager(
        entry = CacheEntry(ListKeys.COLLECTIONS_FEED, CacheTtl.Feed),
        rows = cache.collectionRows(collectionDao),
        fetch = { page, size -> collectionRemoteDataSource.getCollections(page = page, size = size) }
    )

    override fun getCollectionFlow(id: String): Flow<Resource<PhotoCollection>> = cache.refreshableFlow(
        entry = CacheEntry(ItemKeys.collection(id), CacheTtl.Item, LoadPolicy.OnceOnly),
        source = ItemSource(
            roomFlow = { collectionDao.observe(id) },
            remoteCall = { collectionRemoteDataSource.getCollection(id = id) },
            save = cache.store::saveCollection,
            toDomain = { entity -> entity.toDomain() }
        )
    )

    override fun getCollectionPhotosFlow(
        id: String,
        orientation: PhotoOrientation?,
        order: PhotosOrder?
    ): Flow<PagingData<Photo>> = cache.pager(
        entry = CacheEntry(ListKeys.collectionPhotos(id, orientation, order), CacheTtl.Feed),
        rows = cache.photoRows(photoDao),
        fetch = { page, size ->
            collectionRemoteDataSource.getCollectionPhotos(
                id = id,
                page = page,
                size = size,
                orientation = orientation,
                order = order
            )
        }
    )

    override fun getRelatedCollectionsFlow(id: String): Flow<Resource<List<PhotoCollection>>> {
        val listKey = ListKeys.relatedCollections(id)

        return cache.refreshableListFlow(
            entry = CacheEntry(listKey, CacheTtl.Feed),
            source = ListSource(
                roomFlow = { collectionDao.observeList(listKey = listKey, limit = DEFAULT_PAGE_SIZE) },
                remoteCall = { collectionRemoteDataSource.getRelatedCollections(id = id) },
                save = { collections -> cache.store.saveCollectionList(listKey, collections) },
                toDomain = { entity -> entity.toDomain() }
            )
        )
    }

    override suspend fun createCollection(
        title: String,
        description: String?,
        isPrivate: Boolean?
    ): Response<PhotoCollection> = changes.await(cache.dispatchers.io) {
        collectionRemoteDataSource.createCollection(
            title = title,
            description = description,
            isPrivate = isPrivate
        ).onSuccess { collection -> saveChanged(collection) }
    }

    override suspend fun updateCollection(
        id: String,
        title: String?,
        description: String?,
        isPrivate: Boolean?
    ): Response<PhotoCollection> = changes.await(cache.dispatchers.io) {
        collectionRemoteDataSource.updateCollection(
            id = id,
            title = title,
            description = description,
            isPrivate = isPrivate
        ).onSuccess { collection -> saveChanged(collection) }
    }

    override suspend fun deleteCollection(id: String): Response<Unit> = changes.await(cache.dispatchers.io) {
        collectionRemoteDataSource.deleteCollection(id = id)
            .onSuccess {
                cache.loader.saveQuietly {
                    collectionDao.delete(id)
                    cache.store.invalidateLists(ListKeys.COLLECTIONS_PREFIX)
                }
            }
    }

    override suspend fun addPhotoToCollection(
        collectionId: String,
        photoId: String
    ): Response<CollectionPhotoChange> = changes.await(cache.dispatchers.io) {
        collectionRemoteDataSource.addPhotoToCollection(collectionId = collectionId, photoId = photoId)
            .onSuccess { change -> saveChangedMembership(change, photoId, isMember = true) }
    }

    override suspend fun removePhotoFromCollection(
        collectionId: String,
        photoId: String
    ): Response<CollectionPhotoChange> = changes.await(cache.dispatchers.io) {
        collectionRemoteDataSource.removePhotoFromCollection(collectionId = collectionId, photoId = photoId)
            .onSuccess { change -> saveChangedMembership(change, photoId, isMember = false) }
    }

    /**
     * The collection changed on the backend: its row is replaced by the answer, so every screen showing it updates,
     * and every list of collections is loaded again the next time it opens (titles and counters changed), while the
     * saved lists stay on screen.
     */
    private suspend fun saveChanged(collection: PhotoCollection) {
        cache.loader.saveQuietly {
            cache.store.saveCollection(collection)
            cache.store.invalidateLists(ListKeys.COLLECTIONS_PREFIX)
        }
    }

    /** Besides the collection, the photo itself changed: it carries the ids of the user's collections that hold it. */
    private suspend fun saveChangedMembership(change: CollectionPhotoChange, photoId: String, isMember: Boolean) {
        saveChanged(change.collection)
        cache.loader.saveQuietly {
            cache.store.changePhotoMembership(
                photoId = photoId,
                collectionId = change.collection.id,
                isMember = isMember
            )
        }
    }
}