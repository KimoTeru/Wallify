package org.kimoteru.wallify.core.data.cache

import androidx.paging.PagingSource
import org.kimoteru.wallify.core.database.dao.CollectionDao
import org.kimoteru.wallify.core.database.dao.PhotoDao
import org.kimoteru.wallify.core.database.dao.TopicDao
import org.kimoteru.wallify.core.database.dao.UserDao
import org.kimoteru.wallify.core.database.entity.CollectionEntity
import org.kimoteru.wallify.core.database.entity.PhotoEntity
import org.kimoteru.wallify.core.database.entity.TopicEntity
import org.kimoteru.wallify.core.database.entity.UserEntity
import org.kimoteru.wallify.core.database.entity.toDomain
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.topic.Topic
import org.kimoteru.wallify.core.model.user.User

/** The table that holds the elements of a paged list: how the [pager] reads them ([E]) and writes them ([T]). */
internal class ListRows<E : Any, T : Any>(
    /** The saved rows of the list with this key, in its order. */
    val pagingSource: (listKey: String) -> PagingSource<Int, E>,
    val toDomain: (E) -> T,
    /** The id an element has in the order of a list. */
    val itemId: (T) -> String,
    val save: suspend (items: List<T>) -> Unit
)

/** Lists of photos: what a list brings is a summary, the details saved earlier stay. */
internal fun BackendCache.photoRows(dao: PhotoDao): ListRows<PhotoEntity, Photo> = ListRows(
    pagingSource = dao::pagingSource,
    toDomain = { entity -> entity.toDomain() },
    itemId = { photo -> photo.id },
    save = store::savePhotoSummaries
)

/** Lists of collections. */
internal fun BackendCache.collectionRows(dao: CollectionDao): ListRows<CollectionEntity, PhotoCollection> = ListRows(
    pagingSource = dao::pagingSource,
    toDomain = { entity -> entity.toDomain() },
    itemId = { collection -> collection.id },
    save = store::saveCollections
)

/** Lists of topics. */
internal fun BackendCache.topicRows(dao: TopicDao): ListRows<TopicEntity, Topic> = ListRows(
    pagingSource = dao::pagingSource,
    toDomain = { entity -> entity.toDomain() },
    itemId = { topic -> topic.id },
    save = store::saveTopics
)

/** Lists of users: summaries, like [photoRows]. */
internal fun BackendCache.userRows(dao: UserDao): ListRows<UserEntity, User> = ListRows(
    pagingSource = dao::pagingSource,
    toDomain = { entity -> entity.toDomain() },
    itemId = { user -> user.id },
    save = store::saveUserSummaries
)