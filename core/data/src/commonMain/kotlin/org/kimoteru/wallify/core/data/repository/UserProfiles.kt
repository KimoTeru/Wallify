package org.kimoteru.wallify.core.data.repository

import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.data.cache.BackendCache
import org.kimoteru.wallify.core.data.cache.CacheEntry
import org.kimoteru.wallify.core.data.cache.CacheTtl
import org.kimoteru.wallify.core.data.cache.ItemKeys
import org.kimoteru.wallify.core.data.cache.ItemSource
import org.kimoteru.wallify.core.data.cache.StatisticsKeys
import org.kimoteru.wallify.core.data.cache.refreshableFlow
import org.kimoteru.wallify.core.data.remote.UserRemoteDataSource
import org.kimoteru.wallify.core.database.dao.StatsDao
import org.kimoteru.wallify.core.database.dao.UserDao
import org.kimoteru.wallify.core.database.entity.toDomain
import org.kimoteru.wallify.core.model.stats.Statistics
import org.kimoteru.wallify.core.model.user.User
import org.koin.core.annotation.Factory

/** The profile of any user and its statistics, and the page of the site to upload a photo to. */
@Factory
class UserProfiles(
    private val userRemoteDataSource: UserRemoteDataSource,
    private val userDao: UserDao,
    private val statsDao: StatsDao,
    private val cache: BackendCache
) {

    /** The page of the site where a photo is uploaded. */
    val uploadPageUrl: String get() = userRemoteDataSource.uploadPageUrl

    /** The profile of [username]. */
    fun getUserFlow(username: String): Flow<Resource<User>> = cache.refreshableFlow(
        entry = CacheEntry(ItemKeys.user(username), CacheTtl.Item),
        source = ItemSource(
            roomFlow = { userDao.observeByUsername(username) },
            remoteCall = { userRemoteDataSource.getUser(username = username) },
            save = cache.store::saveUser,
            toDomain = { entity -> entity.toDomain() }
        )
    )

    /** The views and downloads of the photos of [username] for the last [quantity] days. */
    fun getStatisticsFlow(username: String, quantity: Int?): Flow<Resource<Statistics>> {
        val key = StatisticsKeys.user(username, quantity)

        return cache.refreshableFlow(
            entry = CacheEntry(ItemKeys.userStatistics(username, quantity), CacheTtl.Stats),
            source = ItemSource(
                roomFlow = { statsDao.observeStatistics(key) },
                remoteCall = { userRemoteDataSource.getUserStatistics(username = username, quantity = quantity) },
                save = { statistics -> cache.store.saveStatistics(key, statistics) },
                toDomain = { entity -> entity.toDomain() }
            )
        )
    }
}