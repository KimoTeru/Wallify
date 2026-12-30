package org.kimoteru.wallify.core.data.repository

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.data.cache.BackendCache
import org.kimoteru.wallify.core.data.cache.CacheEntry
import org.kimoteru.wallify.core.data.cache.CacheTtl
import org.kimoteru.wallify.core.data.cache.ItemKeys
import org.kimoteru.wallify.core.data.cache.ItemSource
import org.kimoteru.wallify.core.data.cache.ListKeys
import org.kimoteru.wallify.core.data.cache.LoadPolicy
import org.kimoteru.wallify.core.data.cache.pager
import org.kimoteru.wallify.core.data.cache.photoRows
import org.kimoteru.wallify.core.data.cache.refreshableFlow
import org.kimoteru.wallify.core.data.cache.topicRows
import org.kimoteru.wallify.core.data.remote.TopicRemoteDataSource
import org.kimoteru.wallify.core.database.dao.PhotoDao
import org.kimoteru.wallify.core.database.dao.TopicDao
import org.kimoteru.wallify.core.database.entity.toDomain
import org.kimoteru.wallify.core.domain.repository.TopicRepository
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.PhotosOrder
import org.kimoteru.wallify.core.model.topic.Topic
import org.kimoteru.wallify.core.model.topic.TopicsOrder
import org.koin.core.annotation.Singleton

/** [TopicRepository] over the cache: the topics and their photos are read from the database. */
@Singleton
class TopicRepositoryImpl(
    private val topicRemoteDataSource: TopicRemoteDataSource,
    private val topicDao: TopicDao,
    private val photoDao: PhotoDao,
    private val cache: BackendCache
) : TopicRepository {

    override fun getTopicsFlow(ids: List<String>, order: TopicsOrder?): Flow<PagingData<Topic>> = cache.pager(
        entry = CacheEntry(ListKeys.topics(ids, order), CacheTtl.Slow),
        rows = cache.topicRows(topicDao),
        fetch = { page, size ->
            topicRemoteDataSource.getTopics(ids = ids, order = order, page = page, size = size)
        }
    )

    override fun getTopicFlow(idOrSlug: String): Flow<Resource<Topic>> = cache.refreshableFlow(
        entry = CacheEntry(ItemKeys.topic(idOrSlug), CacheTtl.Item, LoadPolicy.OnceOnly),
        source = ItemSource(
            roomFlow = { topicDao.observeByIdOrSlug(idOrSlug) },
            remoteCall = { topicRemoteDataSource.getTopic(idOrSlug = idOrSlug) },
            save = cache.store::saveTopic,
            toDomain = { entity -> entity.toDomain() }
        )
    )

    override fun getTopicPhotosFlow(
        idOrSlug: String,
        orientation: PhotoOrientation?,
        order: PhotosOrder?
    ): Flow<PagingData<Photo>> = cache.pager(
        entry = CacheEntry(ListKeys.topicPhotos(idOrSlug, orientation, order), CacheTtl.Feed),
        rows = cache.photoRows(photoDao),
        fetch = { page, size ->
            topicRemoteDataSource.getTopicPhotos(
                idOrSlug = idOrSlug,
                orientation = orientation,
                order = order,
                page = page,
                size = size
            )
        }
    )
}