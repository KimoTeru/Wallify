package org.kimoteru.wallify.core.data.repository

import androidx.paging.PagingData
import kotlin.time.Duration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.map
import org.kimoteru.wallify.core.common.response.onSuccess
import org.kimoteru.wallify.core.data.cache.CacheLoader
import org.kimoteru.wallify.core.data.cache.CacheStore
import org.kimoteru.wallify.core.data.cache.CacheTtl
import org.kimoteru.wallify.core.data.cache.ItemKeys
import org.kimoteru.wallify.core.data.cache.ListKeys
import org.kimoteru.wallify.core.data.cache.LoadPolicy
import org.kimoteru.wallify.core.data.cache.canUseStaleData
import org.kimoteru.wallify.core.data.cache.pager
import org.kimoteru.wallify.core.data.cache.refreshableFlow
import org.kimoteru.wallify.core.data.download.FileDownloader
import org.kimoteru.wallify.core.data.remote.PhotoRemoteDataSource
import org.kimoteru.wallify.core.data.session.AccountChanges
import org.kimoteru.wallify.core.database.dao.PhotoDao
import org.kimoteru.wallify.core.database.entity.toDomain
import org.kimoteru.wallify.core.domain.repository.PhotoRepository
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.RandomPhotoQuery
import org.kimoteru.wallify.core.model.photo.UpdatePhotoParams
import org.koin.core.annotation.Singleton

@Singleton
class PhotoRepositoryImpl(
    private val photoRemoteDataSource: PhotoRemoteDataSource,
    private val photoDao: PhotoDao,
    private val cacheLoader: CacheLoader,
    private val cacheStore: CacheStore,
    private val fileDownloader: FileDownloader,
    private val dispatchers: AppDispatchers,
    private val changes: AccountChanges
) : PhotoRepository {

    override fun getPhotosFlow(): Flow<PagingData<Photo>> {
        return cacheLoader.pager(
            dispatchers = dispatchers,
            listKey = ListKeys.PHOTOS_FEED,
            ttl = CacheTtl.Feed,
            pagingSource = { photoDao.pagingSource(ListKeys.PHOTOS_FEED) },
            toDomain = { entity -> entity.toDomain() },
            itemId = { photo -> photo.id },
            fetch = { page, size -> photoRemoteDataSource.getPhotos(page = page, size = size) },
            saveItems = cacheStore::savePhotoSummaries
        )
    }

    override fun getPhotoFlow(id: String): Flow<Resource<Photo>> {
        return refreshableFlow(
            loader = cacheLoader,
            dispatchers = dispatchers,
            key = ItemKeys.photo(id),
            ttl = CacheTtl.Photo,
            policy = LoadPolicy.OpenedByUser,
            roomFlow = { photoDao.observe(id) },
            remoteCall = { photoRemoteDataSource.getPhoto(id = id) },
            save = cacheStore::savePhoto,
            toDomain = { entity -> entity.toDomain() }
        )
    }

    /** Every call asks the backend for a new photo; the answer is saved with the other photos. */
    override suspend fun getRandomPhoto(query: RandomPhotoQuery): Response<Photo> =
        withContext(dispatchers.io) {
            photoRemoteDataSource.getRandomPhoto(query = query)
                .onSuccess { photo -> cacheLoader.saveQuietly { cacheStore.savePhotoSummaries(listOf(photo)) } }
        }

    /**
     * With [forceRefresh] every call asks the backend for a new set and saves it. When the backend cannot answer (no
     * connection, the request limit), the last saved set for the same request is shown instead of an error. Without
     * it a set saved less than [CacheTtl.Feed] ago is returned as it is.
     */
    override suspend fun getRandomPhotos(
        count: Int,
        query: RandomPhotoQuery,
        forceRefresh: Boolean
    ): Response<List<Photo>> = randomSet(
        listKey = ListKeys.randomPhotos(count, query),
        count = count,
        query = query,
        ttl = if (forceRefresh) Duration.ZERO else CacheTtl.Feed
    )

    /**
     * The set saved under [listKey], while it is younger than [ttl] or the background may not ask for another one, or
     * a new set, which takes its place. A zero [ttl] always asks: the user wants another set.
     */
    private suspend fun randomSet(
        listKey: String,
        count: Int,
        query: RandomPhotoQuery,
        ttl: Duration
    ): Response<List<Photo>> = withContext(dispatchers.io) {
        if (ttl > Duration.ZERO) {
            val saved = photoDao.getList(listKey, count)
            val needsLoad = cacheLoader.needsLoad(listKey, ttl, hasSaved = saved.isNotEmpty())
            if (!needsLoad && saved.isNotEmpty()) {
                return@withContext Response.Success(saved.map { entity -> entity.toDomain() })
            }
        }

        when (val response = photoRemoteDataSource.getRandomPhotos(count = count, query = query)) {
            is Response.Success -> {
                cacheLoader.saveQuietly { cacheStore.savePhotoList(listKey, response.data) }
                response
            }
            is Response.Error -> {
                val saved = if (response.errorData.canUseStaleData()) photoDao.getList(listKey, count) else emptyList()
                if (saved.isEmpty()) response else Response.Success(saved.map { entity -> entity.toDomain() })
            }
        }
    }

    /** A download is an action: it is reported every time and never answered from the database. */
    override suspend fun trackDownload(photoId: String, quality: ImageQuality): Response<String> =
        withContext(dispatchers.io) {
            photoRemoteDataSource.trackDownload(id = photoId, quality = quality)
        }

    override suspend fun getOriginalSize(photo: Photo): Response<Long> = fileDownloader.sizeOf(photo.urls.raw)

    override suspend fun updatePhoto(id: String, params: UpdatePhotoParams): Response<Photo> =
        changes.await(dispatchers.io) {
            photoRemoteDataSource.updatePhoto(id = id, params = params)
                .onSuccess { photo -> cacheLoader.saveQuietly { cacheStore.savePhoto(photo) } }
        }
}