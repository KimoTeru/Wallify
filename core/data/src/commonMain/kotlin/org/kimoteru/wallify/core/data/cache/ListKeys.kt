package org.kimoteru.wallify.core.data.cache

import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.PhotosOrder
import org.kimoteru.wallify.core.model.photo.RandomPhotoQuery
import org.kimoteru.wallify.core.model.photo.SearchPhotosQuery
import org.kimoteru.wallify.core.model.photo.UserPhotosOrder
import org.kimoteru.wallify.core.model.topic.TopicsOrder

/**
 * Keys of the saved lists (`list_entry.listKey`, `list_state.listKey`). A key says what the list holds and with
 * which parameters, so two screens with the same parameters share one list and different parameters never mix.
 * Every key starts with the kind of the list, which lets a write drop the freshness of a whole kind
 * (see [COLLECTIONS_PREFIX]).
 */
internal object ListKeys {

    /** All lists whose items are collections or depend on them: collections of everyone and of a user, their photos. */
    const val COLLECTIONS_PREFIX = "collections:"

    /** Lists of the photos of one user. */
    const val USER_PHOTOS_PREFIX = "users:photos:"

    /** The photos of the main feed. */
    const val PHOTOS_FEED = "photos:feed"

    /** The collections of everyone. */
    const val COLLECTIONS_FEED = "collections:feed"

    /** A random set of [count] photos. */
    fun randomPhotos(count: Int, query: RandomPhotoQuery): String =
        "photos:random:$count:" + listOf(
            query.collectionIds.joinToString(","),
            query.topics.joinToString(","),
            query.username.orEmpty(),
            query.query.orEmpty(),
            query.orientation?.name.orEmpty(),
            query.contentFilter?.name.orEmpty()
        ).joinToString("|")

    /** The photos of one collection. */
    fun collectionPhotos(id: String, orientation: PhotoOrientation?, order: PhotosOrder?): String =
        "collections:photos:$id:${orientation?.name.orEmpty()}:${order?.name.orEmpty()}"

    /** The collections similar to one. */
    fun relatedCollections(id: String): String = "collections:related:$id"

    /** The collections of one user, in any letter case of the name. */
    fun userCollections(username: String): String = "collections:user:${username.lowercase()}"

    /** The list of topics. */
    fun topics(ids: List<String>, order: TopicsOrder?): String =
        "topics:feed:${ids.joinToString(",")}:${order?.name.orEmpty()}"

    /** The photos of one topic. */
    fun topicPhotos(idOrSlug: String, orientation: PhotoOrientation?, order: PhotosOrder?): String =
        "topics:photos:$idOrSlug:${orientation?.name.orEmpty()}:${order?.name.orEmpty()}"

    /** Every photo list of one user, whatever the order and orientation. */
    fun userPhotosPrefix(username: String): String = "$USER_PHOTOS_PREFIX${username.lowercase()}:"

    /** The photos of one user. */
    fun userPhotos(username: String, order: UserPhotosOrder?, orientation: PhotoOrientation?): String =
        "${userPhotosPrefix(username)}${order?.name.orEmpty()}:${orientation?.name.orEmpty()}"

    /** The photos found by a search, a list per language; the case of the text does not matter. */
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

    /** The collections found by a search. */
    fun searchCollections(query: String): String = "search:collections:${query.trim().lowercase()}"

    /** The users found by a search. */
    fun searchUsers(query: String): String = "search:users:${query.trim().lowercase()}"
}

/** Keys of the saved statistics rows. */
internal object StatisticsKeys {
    /** The statistics of one user for [quantity] days. */
    fun user(username: String, quantity: Int?): String = "user:${username.lowercase()}:${quantity ?: 0}"
}

/**
 * Keys under which `list_state` keeps the age of single items (the same table as for lists, told apart by the
 * `item:` start). The key of a statistics row is `item:` + its [StatisticsKeys] key, which is how the rows of
 * statistics whose age was pruned are found.
 */
internal object ItemKeys {

    /** Every item key of one user: the profile and the statistics. */
    fun userPrefix(username: String): String = "item:user:${username.lowercase()}:"

    /** The full profile of a user. */
    fun user(username: String): String = "${userPrefix(username)}profile"

    /** The statistics of a user. */
    fun userStatistics(username: String, quantity: Int?): String = "item:${StatisticsKeys.user(username, quantity)}"

    /** The full photo. */
    fun photo(id: String): String = "item:photo:$id:details"

    /** One collection. */
    fun collection(id: String): String = "item:collection:$id"

    /** One topic. */
    fun topic(idOrSlug: String): String = "item:topic:$idOrSlug"
}