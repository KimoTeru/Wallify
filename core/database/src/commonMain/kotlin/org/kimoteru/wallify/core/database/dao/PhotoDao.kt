package org.kimoteru.wallify.core.database.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.database.entity.PhotoEntity

/** The saved photos; their order in a list is kept by [ListDao]. */
@Dao
interface PhotoDao {
    /** Saves photos over their old rows. */
    @Upsert
    suspend fun upsertAll(photos: List<PhotoEntity>)

    /** The photo for its screen, emitted again on every change; `null` while it is not saved. */
    @Query("SELECT * FROM photo WHERE id = :id")
    fun observe(id: String): Flow<PhotoEntity?>

    /** The saved row of one photo, to change a part of it. */
    @Query("SELECT * FROM photo WHERE id = :id")
    suspend fun get(id: String): PhotoEntity?

    /** The saved rows of [ids], to compare a new answer with them. */
    @Query("SELECT * FROM photo WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<String>): List<PhotoEntity>

    /** The first [limit] photos of the list [listKey] in the list's order. */
    @Query(
        "SELECT photo.* FROM list_entry INNER JOIN photo ON photo.id = list_entry.itemId " +
            "WHERE list_entry.listKey = :listKey ORDER BY list_entry.position ASC LIMIT :limit"
    )
    suspend fun getList(listKey: String, limit: Int): List<PhotoEntity>

    /** The list in its order; a photo repeated on two pages comes once (`ListDao.countItems`). */
    @Query(
        "SELECT photo.* FROM list_entry INNER JOIN photo ON photo.id = list_entry.itemId " +
            "WHERE list_entry.listKey = :listKey GROUP BY list_entry.itemId ORDER BY MIN(list_entry.position) ASC"
    )
    fun pagingSource(listKey: String): PagingSource<Int, PhotoEntity>

    /** Changes which collections of the user hold the photo, leaving the rest of the row. */
    @Query("UPDATE photo SET currentUserCollectionIds = :collectionIds WHERE id = :id")
    suspend fun updateCollectionIds(id: String, collectionIds: List<String>)

    /** Drops the photos that no saved list holds any more (their lists were pruned). */
    @Query("DELETE FROM photo WHERE id NOT IN (SELECT itemId FROM list_entry)")
    suspend fun deleteUnlisted()

    /** Empties the table when the session ends. */
    @Query("DELETE FROM photo")
    suspend fun deleteAll()
}