package org.kimoteru.wallify.core.data.repository

import androidx.paging.PagingData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import org.kimoteru.wallify.core.common.flow.mapDistinctBy
import org.kimoteru.wallify.core.data.cache.BackendCache
import org.kimoteru.wallify.core.data.cache.CacheEntry
import org.kimoteru.wallify.core.data.cache.CacheTtl
import org.kimoteru.wallify.core.data.cache.ListKeys
import org.kimoteru.wallify.core.data.cache.collectionRows
import org.kimoteru.wallify.core.data.cache.pager
import org.kimoteru.wallify.core.data.cache.photoRows
import org.kimoteru.wallify.core.data.cache.userRows
import org.kimoteru.wallify.core.data.remote.SearchRemoteDataSource
import org.kimoteru.wallify.core.database.dao.CollectionDao
import org.kimoteru.wallify.core.database.dao.PhotoDao
import org.kimoteru.wallify.core.database.dao.UserDao
import org.kimoteru.wallify.core.domain.repository.SearchRepository
import org.kimoteru.wallify.core.domain.repository.UserSettingsRepository
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.SearchPhotosQuery
import org.kimoteru.wallify.core.model.user.User
import org.koin.core.annotation.Singleton

/** [SearchRepository] over the cache: every search is a saved list of its own. */
@Singleton
class SearchRepositoryImpl(
    private val searchRemoteDataSource: SearchRemoteDataSource,
    private val photoDao: PhotoDao,
    private val collectionDao: CollectionDao,
    private val userDao: UserDao,
    private val userSettingsRepository: UserSettingsRepository,
    private val cache: BackendCache
) : SearchRepository {

    /** Searches in the language chosen in the settings and starts over when the choice changes. */
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun searchPhotosFlow(query: SearchPhotosQuery): Flow<PagingData<Photo>> {
        return userSettingsRepository.observe()
            .mapDistinctBy { settings -> settings.languageTag }
            .flatMapLatest { languageTag -> photosIn(query, languageTag) }
    }

    /** The photos found for [query] in the language of [languageTag]. */
    private fun photosIn(query: SearchPhotosQuery, languageTag: String?): Flow<PagingData<Photo>> = cache.pager(
        entry = CacheEntry(ListKeys.searchPhotos(query, languageTag), CacheTtl.Feed),
        rows = cache.photoRows(photoDao),
        fetch = { page, size ->
            searchRemoteDataSource.searchPhotos(query = query, languageTag = languageTag, page = page, size = size)
        }
    )

    override fun searchCollectionsFlow(query: String): Flow<PagingData<PhotoCollection>> = cache.pager(
        entry = CacheEntry(ListKeys.searchCollections(query), CacheTtl.Feed),
        rows = cache.collectionRows(collectionDao),
        fetch = { page, size -> searchRemoteDataSource.searchCollections(query = query, page = page, size = size) }
    )

    override fun searchUsersFlow(query: String): Flow<PagingData<User>> = cache.pager(
        entry = CacheEntry(ListKeys.searchUsers(query), CacheTtl.Feed),
        rows = cache.userRows(userDao),
        fetch = { page, size -> searchRemoteDataSource.searchUsers(query = query, page = page, size = size) }
    )
}