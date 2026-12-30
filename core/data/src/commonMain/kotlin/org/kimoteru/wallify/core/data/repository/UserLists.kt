package org.kimoteru.wallify.core.data.repository

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.kimoteru.wallify.core.common.paging.DEFAULT_PAGE_SIZE
import org.kimoteru.wallify.core.common.paging.FIRST_PAGE
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.data.cache.BackendCache
import org.kimoteru.wallify.core.data.cache.CacheEntry
import org.kimoteru.wallify.core.data.cache.CacheTtl
import org.kimoteru.wallify.core.data.cache.ItemKeys
import org.kimoteru.wallify.core.data.cache.ListKeys
import org.kimoteru.wallify.core.data.cache.ListSource
import org.kimoteru.wallify.core.data.cache.collectionRows
import org.kimoteru.wallify.core.data.cache.pager
import org.kimoteru.wallify.core.data.cache.photoRows
import org.kimoteru.wallify.core.data.cache.refreshableListFlow
import org.kimoteru.wallify.core.data.remote.UserRemoteDataSource
import org.kimoteru.wallify.core.database.dao.CollectionDao
import org.kimoteru.wallify.core.database.dao.PhotoDao
import org.kimoteru.wallify.core.database.entity.toDomain
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.UserPhotosOrder
import org.koin.core.annotation.Factory

/** The photos and collections of any user. */
@Factory
class UserLists(
    private val userRemoteDataSource: UserRemoteDataSource,
    private val photoDao: PhotoDao,
    private val collectionDao: CollectionDao,
    private val cache: BackendCache
) {

    /** The photos of [username], paged. */
    fun getPhotosFlow(
        username: String,
        order: UserPhotosOrder?,
        orientation: PhotoOrientation?
    ): Flow<PagingData<Photo>> = cache.pager(
        entry = CacheEntry(ListKeys.userPhotos(username, order, orientation), CacheTtl.Feed),
        rows = cache.photoRows(photoDao),
        fetch = { page, size ->
            userRemoteDataSource.getUserPhotos(
                username = username,
                page = page,
                size = size,
                order = order,
                orientation = orientation
            )
        }
    )

    /** Forgets the age of the photos and the profile of [username], so both are loaded again. */
    suspend fun invalidatePhotos(username: String): Unit = withContext(cache.dispatchers.io) {
        cache.store.invalidateLists(ListKeys.userPhotosPrefix(username))
        cache.store.invalidateLists(ItemKeys.userPrefix(username))
    }

    /** The collections of [username], paged. */
    fun getCollectionsFlow(username: String): Flow<PagingData<PhotoCollection>> = cache.pager(
        entry = CacheEntry(ListKeys.userCollections(username), CacheTtl.UserCollections),
        rows = cache.collectionRows(collectionDao),
        fetch = { page, size ->
            userRemoteDataSource.getUserCollections(username = username, page = page, size = size)
        }
    )

    /** The first page of the collections of [username] as one list. */
    fun getCollectionListFlow(username: String): Flow<Resource<List<PhotoCollection>>> {
        val listKey = ListKeys.userCollections(username)

        return cache.refreshableListFlow(
            entry = CacheEntry(listKey, CacheTtl.UserCollections),
            source = ListSource(
                roomFlow = { collectionDao.observeList(listKey = listKey, limit = DEFAULT_PAGE_SIZE) },
                remoteCall = { firstCollections(username) },
                save = { collections -> cache.store.saveCollectionList(listKey, collections) },
                toDomain = { entity -> entity.toDomain() }
            )
        )
    }

    /** The first page of the collections of [username] from the backend. */
    private suspend fun firstCollections(username: String) =
        userRemoteDataSource.getUserCollections(username = username, page = FIRST_PAGE, size = DEFAULT_PAGE_SIZE)
}