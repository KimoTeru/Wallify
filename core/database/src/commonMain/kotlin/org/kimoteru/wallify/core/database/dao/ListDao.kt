package org.kimoteru.wallify.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import org.kimoteru.wallify.core.database.entity.ListEntryEntity
import org.kimoteru.wallify.core.database.entity.ListStateEntity

/** Order and freshness of the saved lists; the items themselves live in their own tables. */
@Dao
interface ListDao {
    /** Writes places of a list, over whatever held them. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntries(entries: List<ListEntryEntity>)

    /** Drops the tail of a list after a refresh made it shorter. */
    @Query("DELETE FROM list_entry WHERE listKey = :listKey AND position >= :fromPosition")
    suspend fun deleteEntriesFrom(listKey: String, fromPosition: Int)

    /** Saved rows of the list: the backend counts its pages by them, so a repeated item counts every time. */
    @Query("SELECT COUNT(*) FROM list_entry WHERE listKey = :listKey")
    suspend fun countEntries(listKey: String): Int

    /**
     * Items the screen gets from the list. The backend repeats an item on the next page when a new one was added
     * above it meanwhile; the paging sources show it once, at its first place.
     */
    @Query("SELECT COUNT(DISTINCT itemId) FROM list_entry WHERE listKey = :listKey")
    suspend fun countItems(listKey: String): Int

    /**
     * Ids saved at the positions [fromPosition] until [toPosition] of the list, in order. A write compares them with
     * the new ones first: Room invalidates every reader of `list_entry` on any write, even of equal rows.
     */
    @Query(
        "SELECT itemId FROM list_entry WHERE listKey = :listKey AND position >= :fromPosition " +
            "AND position < :toPosition ORDER BY position ASC"
    )
    suspend fun getItemIds(listKey: String, fromPosition: Int, toPosition: Int): List<String>

    /** Freshness of a list or of a single item (see [ListStateEntity]). */
    @Upsert
    suspend fun upsertState(state: ListStateEntity)

    /** When the list or item was loaded, `null` when it has no state row. */
    @Query("SELECT updatedAtEpochMillis FROM list_state WHERE listKey = :listKey")
    suspend fun getUpdatedAt(listKey: String): Long?

    /** Whether the saved list reached its last page; `null` when the list has no state row. */
    @Query("SELECT isEnded FROM list_state WHERE listKey = :listKey")
    suspend fun isEnded(listKey: String): Boolean?

    /** Sets the end of a list that has a state row, without touching its age. */
    @Query("UPDATE list_state SET isEnded = :isEnded WHERE listKey = :listKey")
    suspend fun setEnded(listKey: String, isEnded: Boolean)

    /**
     * Makes the lists whose key starts with [prefix] stale: they are loaded again the next time they are opened,
     * while the saved items stay on screen until the new ones arrive. `substr`, not `LIKE`, so `_` and `%` in a key
     * stay plain.
     */
    @Query("DELETE FROM list_state WHERE substr(listKey, 1, length(:prefix)) = :prefix")
    suspend fun deleteStatesByPrefix(prefix: String)

    /** Drops the order of the lists last loaded before [threshold]; their states go with [deleteStatesBefore]. */
    @Query(
        "DELETE FROM list_entry WHERE listKey IN " +
            "(SELECT listKey FROM list_state WHERE updatedAtEpochMillis < :threshold)"
    )
    suspend fun deleteEntriesOfStatesBefore(threshold: Long)

    /** Forgets the lists and items last loaded before [threshold]. */
    @Query("DELETE FROM list_state WHERE updatedAtEpochMillis < :threshold")
    suspend fun deleteStatesBefore(threshold: Long)

    /** Forgets the order of every list when the session ends. */
    @Query("DELETE FROM list_entry")
    suspend fun deleteAllEntries()

    /** Forgets the age of everything when the session ends. */
    @Query("DELETE FROM list_state")
    suspend fun deleteAllStates()
}