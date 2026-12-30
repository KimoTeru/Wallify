package org.kimoteru.wallify.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import org.kimoteru.wallify.core.database.entity.ListEntryEntity
import org.kimoteru.wallify.core.database.entity.ListStateEntity

@Dao
interface ListDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntries(entries: List<ListEntryEntity>)

    @Query("DELETE FROM list_entry WHERE listKey = :listKey AND position >= :fromPosition")
    suspend fun deleteEntriesFrom(listKey: String, fromPosition: Int)

    /** The backend counts its pages by saved rows, so a repeated item counts every time. */
    @Query("SELECT COUNT(*) FROM list_entry WHERE listKey = :listKey")
    suspend fun countEntries(listKey: String): Int

    /**
     * The backend repeats an item on the next page when a new one was added above it meanwhile; the paging sources
     * show it once, at its first place.
     */
    @Query("SELECT COUNT(DISTINCT itemId) FROM list_entry WHERE listKey = :listKey")
    suspend fun countItems(listKey: String): Int

    /**
     * A write compares these with the new ids first: Room invalidates every reader of `list_entry` on any write, even
     * of equal rows.
     */
    @Query(
        "SELECT itemId FROM list_entry WHERE listKey = :listKey AND position >= :fromPosition " +
            "AND position < :toPosition ORDER BY position ASC"
    )
    suspend fun getItemIds(listKey: String, fromPosition: Int, toPosition: Int): List<String>

    @Upsert
    suspend fun upsertState(state: ListStateEntity)

    @Query("SELECT updatedAtEpochMillis FROM list_state WHERE listKey = :listKey")
    suspend fun getUpdatedAt(listKey: String): Long?

    @Query("SELECT isEnded FROM list_state WHERE listKey = :listKey")
    suspend fun isEnded(listKey: String): Boolean?

    @Query("UPDATE list_state SET isEnded = :isEnded WHERE listKey = :listKey")
    suspend fun setEnded(listKey: String, isEnded: Boolean)

    /**
     * Stale lists are loaded again when opened, while their saved items stay on screen until the new ones arrive.
     * `substr`, not `LIKE`, so `_` and `%` in a key stay plain.
     */
    @Query("DELETE FROM list_state WHERE substr(listKey, 1, length(:prefix)) = :prefix")
    suspend fun deleteStatesByPrefix(prefix: String)

    /** Call before [deleteStatesBefore]: it finds the lists by their states. */
    @Query(
        "DELETE FROM list_entry WHERE listKey IN " +
            "(SELECT listKey FROM list_state WHERE updatedAtEpochMillis < :threshold)"
    )
    suspend fun deleteEntriesOfStatesBefore(threshold: Long)

    @Query("DELETE FROM list_state WHERE updatedAtEpochMillis < :threshold")
    suspend fun deleteStatesBefore(threshold: Long)

    @Query("DELETE FROM list_entry")
    suspend fun deleteAllEntries()

    @Query("DELETE FROM list_state")
    suspend fun deleteAllStates()
}