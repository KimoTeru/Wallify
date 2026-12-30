package org.kimoteru.wallify.core.database.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.database.entity.CollectionEntity

/** The saved collections; their order in a list is kept by [ListDao]. */
@Dao
interface CollectionDao {
    /** Saves one collection over its old row. */
    @Upsert
    suspend fun upsert(collection: CollectionEntity)

    /** Saves the collections of a list over their old rows. */
    @Upsert
    suspend fun upsertAll(collections: List<CollectionEntity>)

    /** The collection for its screen, emitted again on every change; `null` while it is not saved. */
    @Query("SELECT * FROM `collection` WHERE id = :id")
    fun observe(id: String): Flow<CollectionEntity?>

    /** The saved rows of [ids], to compare a new answer with them. */
    @Query("SELECT * FROM `collection` WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<String>): List<CollectionEntity>

    /** The first [limit] collections of the list [listKey] in the list's order, each once like in [pagingSource]. */
    @Query(
        "SELECT `collection`.* FROM list_entry " +
            "INNER JOIN `collection` ON `collection`.id = list_entry.itemId " +
            "WHERE list_entry.listKey = :listKey " +
            "GROUP BY list_entry.itemId ORDER BY MIN(list_entry.position) ASC LIMIT :limit"
    )
    fun observeList(listKey: String, limit: Int): Flow<List<CollectionEntity>>

    /** The list in its order; a collection repeated on two pages comes once (`ListDao.countItems`). */
    @Query(
        "SELECT `collection`.* FROM list_entry " +
            "INNER JOIN `collection` ON `collection`.id = list_entry.itemId " +
            "WHERE list_entry.listKey = :listKey GROUP BY list_entry.itemId ORDER BY MIN(list_entry.position) ASC"
    )
    fun pagingSource(listKey: String): PagingSource<Int, CollectionEntity>

    /** Removes a collection the user has deleted. */
    @Query("DELETE FROM `collection` WHERE id = :id")
    suspend fun delete(id: String)

    /** Drops the collections that no saved list holds any more (their lists were pruned). */
    @Query("DELETE FROM `collection` WHERE id NOT IN (SELECT itemId FROM list_entry)")
    suspend fun deleteUnlisted()

    /** Empties the table when the session ends. */
    @Query("DELETE FROM `collection`")
    suspend fun deleteAll()
}