package org.kimoteru.wallify.core.data.cache

import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.PhotosOrder
import org.kimoteru.wallify.core.model.photo.RandomPhotoQuery
import org.kimoteru.wallify.core.model.photo.SearchPhotosQuery
import org.kimoteru.wallify.core.model.photo.UserPhotosOrder
import org.kimoteru.wallify.core.model.topic.TopicsOrder

/** Every key starts with the kind of its list, so a write can drop the freshness of a whole kind. */
internal object ListKeys {

    /** Lists of collections and lists that depend on them, such as the photos of a collection. */
    const val COLLECTIONS_PREFIX = "collections:"

    const val USER_PHOTOS_PREFIX = "users:photos:"

    const val PHOTOS_FEED = "photos:feed"

    const val COLLECTIONS_FEED = "collections:feed"

    fun randomPhotos(count: Int, query: RandomPhotoQuery): String =
        "photos:random:$count:" + listOf(
            query.collectionIds.joinToString(","),
            query.topics.joinToString(","),
            query.username.orEmpty(),
            query.query.orEmpty(),
            query.orientation?.name.orEmpty(),
            query.contentFilter?.name.orEmpty()
        ).joinToString("|")

    fun collectionPhotos(id: String, orientation: PhotoOrientation?, order: PhotosOrder?): String =
        "collections:photos:$id:${orientation?.name.orEmpty()}:${order?.name.orEmpty()}"

    fun relatedCollections(id: String): String = "collections:related:$id"

    fun userCollections(username: String): String = "collections:user:${username.lowercase()}"

    fun topics(ids: List<String>, order: TopicsOrder?): String =
        "topics:feed:${ids.joinToString(",")}:${order?.name.orEmpty()}"

    fun topicPhotos(idOrSlug: String, orientation: PhotoOrientation?, order: PhotosOrder?): String =
        "topics:photos:$idOrSlug:${orientation?.name.orEmpty()}:${order?.name.orEmpty()}"

    fun userPhotosPrefix(username: String): String = "$USER_PHOTOS_PREFIX${username.lowercase()}:"

    fun userPhotos(username: String, order: UserPhotosOrder?, orientation: PhotoOrientation?): String =
        "${userPhotosPrefix(username)}${order?.name.orEmpty()}:${orientation?.name.orEmpty()}"

    fun searchPhotos(query: SearchPhotosQuery, languageTag: String?): String =
        "search:photos:" + listOf(
            languageTag.orEmpty(),
            query.query.trim().lowercase(),
            query.order?.name.orEmpty(),
            query.collectionIds.joinToString(","),
            query.contentFilter?.name.orEmpty(),
            query.color?.name.orEmpty(),
            query.orientation?.name.orEmpty()
        ).joinToString("|")

    fun searchCollections(query: String): String = "search:collections:${query.trim().lowercase()}"

    fun searchUsers(query: String): String = "search:users:${query.trim().lowercase()}"
}

internal object StatisticsKeys {
    fun user(username: String, quantity: Int?): String = "user:${username.lowercase()}:${quantity ?: 0}"
}

/**
 * `list_state` keeps the age of single items too, told apart by the `item:` start. A statistics row is `item:` + its
 * [StatisticsKeys] key, which is how the rows of statistics whose age was pruned are found.
 */
internal object ItemKeys {

    fun userPrefix(username: String): String = "item:user:${username.lowercase()}:"

    fun user(username: String): String = "${userPrefix(username)}profile"

    fun userStatistics(username: String, quantity: Int?): String = "item:${StatisticsKeys.user(username, quantity)}"

    fun photo(id: String): String = "item:photo:$id:details"

    fun collection(id: String): String = "item:collection:$id"

    fun topic(idOrSlug: String): String = "item:topic:$idOrSlug"
}