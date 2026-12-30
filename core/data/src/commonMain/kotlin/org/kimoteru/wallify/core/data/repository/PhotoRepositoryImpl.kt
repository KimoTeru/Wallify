package org.kimoteru.wallify.core.data.repository

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.onSuccess
import org.kimoteru.wallify.core.data.cache.BackendCache
import org.kimoteru.wallify.core.data.cache.CacheEntry
import org.kimoteru.wallify.core.data.cache.CacheTtl
import org.kimoteru.wallify.core.data.cache.ItemKeys
import org.kimoteru.wallify.core.data.cache.ItemSource
import org.kimoteru.wallify.core.data.cache.ListKeys
import org.kimoteru.wallify.core.data.cache.LoadPolicy
import org.kimoteru.wallify.core.data.cache.canUseStaleData
import org.kimoteru.wallify.core.data.cache.pager
import org.kimoteru.wallify.core.data.cache.photoRows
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

/** [PhotoRepository] over the cache: the feed, one photo, random sets and the change of the user's photo. */
@Singleton
class PhotoRepositoryImpl(
    private val photoRemoteDataSource: PhotoRemoteDataSource,
    private val photoDao: PhotoDao,
    private val cache: BackendCache,
    private val fileDownloader: FileDownloader,
    private val changes: AccountChanges
) : PhotoRepository {

    override fun getPhotosFlow(): Flow<PagingData<Photo>> = cache.pager(
        entry = CacheEntry(ListKeys.PHOTOS_FEED, CacheTtl.Feed),
        rows = cache.photoRows(photoDao),
        fetch = { page, size -> photoRemoteDataSource.getPhotos(page = page, size = size) }
    )

    override fun getPhotoFlow(id: String): Flow<Resource<Photo>> = cache.refreshableFlow(
        entry = CacheEntry(ItemKeys.photo(id), CacheTtl.Photo, LoadPolicy.OpenedByUser),
        source = ItemSource(
            roomFlow = { photoDao.observe(id) },
            remoteCall = { photoRemoteDataSource.getPhoto(id = id) },
            save = cache.store::savePhoto,
            toDomain = { entity -> entity.toDomain() }
        )
    )

    /** Every call asks the backend for a new photo; the answer is saved with the other photos. */
    override suspend fun getRandomPhoto(query: RandomPhotoQuery): Response<Photo> =
        withContext(cache.dispatchers.io) {
            photoRemoteDataSource.getRandomPhoto(query = query)
                .onSuccess { photo -> cache.loader.saveQuietly { cache.store.savePhotoSummaries(listOf(photo)) } }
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
    ): Response<List<Photo>> = withContext(cache.dispatchers.io) {
        val listKey = ListKeys.randomPhotos(count, query)
        // A forced refresh asks whatever the age: the user wants another set.
        val saved = if (forceRefresh) null else savedSetToShow(listKey, count)

        if (saved != null) Response.Success(saved) else newSet(listKey, count, query)
    }

    /**
     * The set saved under [listKey], while it is fresh or the background may not ask for another one; `null` when a
     * new set is to be asked for, and then the request is already counted.
     */
    private suspend fun savedSetToShow(listKey: String, count: Int): List<Photo>? {
        val saved = savedSet(listKey, count)
        val isDue = cache.loader.tryTakeLoad(listKey, CacheTtl.Feed, hasSaved = saved.isNotEmpty())

        return saved.takeUnless { isDue || it.isEmpty() }
    }

    /** A new set, which takes the place of the saved one, or the saved one if the backend cannot answer. */
    private suspend fun newSet(listKey: String, count: Int, query: RandomPhotoQuery): Response<List<Photo>> =
        when (val response = photoRemoteDataSource.getRandomPhotos(count = count, query = query)) {
            is Response.Success -> {
                cache.loader.saveQuietly { cache.store.savePhotoList(listKey, response.data) }
                response
            }
            is Response.Error -> {
                val saved = if (response.errorData.canUseStaleData()) savedSet(listKey, count) else emptyList()
                if (saved.isEmpty()) response else Response.Success(saved)
            }
        }

    /** The photos saved under [listKey], empty when there are none. */
    private suspend fun savedSet(listKey: String, count: Int): List<Photo> =
        photoDao.getList(listKey, count).map { entity -> entity.toDomain() }

    /** A download is an action: it is reported every time and never answered from the database. */
    override suspend fun trackDownload(photoId: String, quality: ImageQuality): Response<String> =
        withContext(cache.dispatchers.io) {
            photoRemoteDataSource.trackDownload(id = photoId, quality = quality)
        }

    override suspend fun getOriginalSize(photo: Photo): Response<Long> = fileDownloader.sizeOf(photo.urls.raw)

    override suspend fun updatePhoto(id: String, params: UpdatePhotoParams): Response<Photo> =
        changes.await(cache.dispatchers.io) {
            photoRemoteDataSource.updatePhoto(id = id, params = params)
                .onSuccess { photo -> cache.loader.saveQuietly { cache.store.savePhoto(photo) } }
        }
}