package org.kimoteru.wallify.core.database.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.common.paging.DEFAULT_PAGE_SIZE
import org.kimoteru.wallify.core.database.entity.CollectionEntity

@Dao
interface CollectionDao {
    @Upsert
    suspend fun upsert(collection: CollectionEntity)

    @Upsert
    suspend fun upsertAll(collections: List<CollectionEntity>)

    @Query("SELECT * FROM `collection` WHERE id = :id")
    fun observe(id: String): Flow<CollectionEntity?>

    @Query("SELECT * FROM `collection` WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<String>): List<CollectionEntity>

    /** Each collection once, as in [pagingSource]. */
    @Query(
        "SELECT `collection`.* FROM list_entry " +
            "INNER JOIN `collection` ON `collection`.id = list_entry.itemId " +
            "WHERE list_entry.listKey = :listKey " +
            "GROUP BY list_entry.itemId ORDER BY MIN(list_entry.position) ASC LIMIT $DEFAULT_PAGE_SIZE"
    )
    fun observeList(listKey: String): Flow<List<CollectionEntity>>

    /** A collection repeated on two pages comes once (`ListDao.countItems`). */
    @Query(
        "SELECT `collection`.* FROM list_entry " +
            "INNER JOIN `collection` ON `collection`.id = list_entry.itemId " +
            "WHERE list_entry.listKey = :listKey GROUP BY list_entry.itemId ORDER BY MIN(list_entry.position) ASC"
    )
    fun pagingSource(listKey: String): PagingSource<Int, CollectionEntity>

    @Query("DELETE FROM `collection` WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM `collection` WHERE id NOT IN (SELECT itemId FROM list_entry)")
    suspend fun deleteUnlisted()

    @Query("DELETE FROM `collection`")
    suspend fun deleteAll()
}