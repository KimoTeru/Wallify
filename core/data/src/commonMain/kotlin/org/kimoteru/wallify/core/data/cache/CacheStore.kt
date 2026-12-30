package org.kimoteru.wallify.core.data.cache

import org.kimoteru.wallify.core.common.paging.DEFAULT_PAGE_SIZE
import org.kimoteru.wallify.core.database.dao.CollectionDao
import org.kimoteru.wallify.core.database.dao.ListDao
import org.kimoteru.wallify.core.database.dao.PhotoDao
import org.kimoteru.wallify.core.database.dao.StatsDao
import org.kimoteru.wallify.core.database.dao.TopicDao
import org.kimoteru.wallify.core.database.dao.UserDao
import org.kimoteru.wallify.core.database.entity.ListStateEntity
import org.kimoteru.wallify.core.database.entity.PhotoEntity
import org.kimoteru.wallify.core.database.entity.UserEntity
import org.kimoteru.wallify.core.database.entity.toEntity
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.stats.Statistics
import org.kimoteru.wallify.core.model.topic.Topic
import org.kimoteru.wallify.core.model.user.User
import org.kimoteru.wallify.core.platform.time.TimeProvider
import org.koin.core.annotation.Singleton

/**
 * Every write of backend data goes through here: a summary from a list endpoint must never wipe saved details.
 * A row is written only when it differs: any write makes Room reload every list on screen, and it loses its scroll.
 */
@Singleton
class CacheStore(
    private val photoDao: PhotoDao,
    private val userDao: UserDao,
    private val collectionDao: CollectionDao,
    private val topicDao: TopicDao,
    private val statsDao: StatsDao,
    private val listDao: ListDao,
    private val time: TimeProvider
) {

    suspend fun savePhotoSummaries(photos: List<Photo>) {
        if (photos.isNotEmpty()) {
            val saved = photoDao.getByIds(photos.map { it.id }).associateBy { it.id }
            val changed = photos
                .map { photo -> photo.toSummaryEntity(saved[photo.id]) }
                .filter { entity -> entity != saved[entity.id] }

            if (changed.isNotEmpty()) photoDao.upsertAll(changed)
        }
    }

    private fun Photo.toSummaryEntity(old: PhotoEntity?): PhotoEntity {
        val summary = toEntity(isDetailed = false).keepingUrlsOf(old)

        return if (old != null && old.isDetailed) {
            summary.copy(
                isPublicDomain = old.isPublicDomain,
                location = old.location,
                coordinates = old.coordinates,
                tags = old.tags,
                downloads = old.downloads,
                exif = old.exif,
                currentUserCollectionIds = old.currentUserCollectionIds,
                isDetailed = true
            )
        } else {
            summary
        }
    }

    suspend fun savePhotoList(listKey: String, photos: List<Photo>) {
        savePhotoSummaries(photos)
        listDao.putEntries(
            listKey = listKey,
            itemIds = photos.map { it.id },
            startPosition = 0,
            isRefresh = true
        )
        listDao.upsertState(ListStateEntity(listKey = listKey, updatedAtEpochMillis = time.nowEpochMillis()))
    }

    suspend fun savePhoto(photo: Photo) {
        val old = photoDao.get(photo.id)
        val entity = photo.toEntity(isDetailed = true).keepingUrlsOf(old)
        if (entity != old) photoDao.upsertAll(listOf(entity))
    }

    /**
     * Every endpoint sends its own copy of the image links (the tracking `ixid` differs), and a changed link makes
     * the image loader fetch the picture again: the photo on screen would blink and the loader's disk cache would miss.
     * So the links saved first stay.
     */
    private fun PhotoEntity.keepingUrlsOf(old: PhotoEntity?): PhotoEntity =
        if (old == null) {
            this
        } else {
            copy(
                urlRaw = old.urlRaw,
                urlFull = old.urlFull,
                urlLarge = old.urlLarge,
                urlRegular = old.urlRegular,
                urlSmall = old.urlSmall,
                urlThumb = old.urlThumb
            )
        }

    suspend fun changePhotoMembership(photoId: String, collectionId: String, isMember: Boolean) {
        val saved = photoDao.get(photoId) ?: return
        val ids = if (isMember) {
            (saved.currentUserCollectionIds + collectionId).distinct()
        } else {
            saved.currentUserCollectionIds - collectionId
        }
        photoDao.updateCollectionIds(id = photoId, collectionIds = ids)
    }

    suspend fun saveUserSummaries(users: List<User>) {
        if (users.isNotEmpty()) {
            val saved = userDao.getByIds(users.map { it.id }).associateBy { it.id }
            val changed = users
                .map { user -> user.toSummaryEntity(saved[user.id]) }
                .filter { entity -> entity != saved[entity.id] }

            if (changed.isNotEmpty()) userDao.upsertAll(changed)
        }
    }

    private fun User.toSummaryEntity(old: UserEntity?): UserEntity {
        val summary = toEntity(isCurrent = old?.isCurrent ?: false, isDetailed = false)
        if (old == null || !old.isDetailed) return summary

        return old.copy(
            username = summary.username,
            name = summary.name,
            profileImage = summary.profileImage,
            profileUrl = summary.profileUrl
        )
    }

    /**
     * The email comes only for the current user, so a saved one is kept. The saved row is found by the id: the username
     * may have been changed on the website, and the signed-in user must not lose the current-user mark with it.
     */
    suspend fun saveUser(user: User) {
        val old = userDao.getByIds(listOf(user.id)).firstOrNull()
        val entity = user.copy(email = user.email ?: old?.email).toEntity(
            isCurrent = old?.isCurrent ?: false,
            isDetailed = true
        )
        if (entity != old) userDao.upsert(entity)
    }

    suspend fun saveCurrentUser(user: User) {
        userDao.upsert(user.toEntity(isCurrent = true, isDetailed = true))
        // The old mark is dropped after the new one is written, not before.
        userDao.unmarkCurrentExcept(user.id)
    }

    suspend fun saveCollections(collections: List<PhotoCollection>) {
        if (collections.isNotEmpty()) {
            val saved = collectionDao.getByIds(collections.map { it.id }).associateBy { it.id }
            val changed = collections.map { it.toEntity() }.filter { entity -> entity != saved[entity.id] }
            if (changed.isNotEmpty()) collectionDao.upsertAll(changed)
        }
    }

    suspend fun saveCollection(collection: PhotoCollection) {
        saveCollections(listOf(collection))
    }

    suspend fun saveCollectionList(listKey: String, collections: List<PhotoCollection>) {
        saveCollections(collections)
        // Like ListRemoteMediator: a short list is the whole list, a full one may continue on the next page, and the
        // pages after it that the profile has saved stay while the first one is the same.
        val isEnded = collections.size < DEFAULT_PAGE_SIZE

        listDao.putEntries(
            listKey = listKey,
            itemIds = collections.map { it.id },
            startPosition = 0,
            isRefresh = true,
            canKeepTail = !isEnded
        )
        listDao.upsertState(
            ListStateEntity(listKey = listKey, updatedAtEpochMillis = time.nowEpochMillis(), isEnded = isEnded)
        )
    }

    suspend fun saveTopics(topics: List<Topic>) {
        if (topics.isNotEmpty()) {
            val saved = topicDao.getByIds(topics.map { it.id }).associateBy { it.id }
            val changed = topics.map { it.toEntity() }.filter { entity -> entity != saved[entity.id] }
            if (changed.isNotEmpty()) topicDao.upsertAll(changed)
        }
    }

    suspend fun saveTopic(topic: Topic) {
        saveTopics(listOf(topic))
    }

    suspend fun saveStatistics(key: String, statistics: Statistics) {
        statsDao.upsertStatistics(statistics.toEntity(key))
    }

    /** What the lists and items under [prefix] hold stays shown; they are loaded again the next time they open. */
    suspend fun invalidateLists(prefix: String) {
        listDao.deleteStatesByPrefix(prefix)
    }
}