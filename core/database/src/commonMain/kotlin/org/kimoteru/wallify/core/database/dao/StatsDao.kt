package org.kimoteru.wallify.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.database.entity.StatisticsEntity

/** The saved statistics of views and downloads, one row per key. */
@Dao
interface StatsDao {
    /** Saves statistics over the old row of the same key. */
    @Upsert
    suspend fun upsertStatistics(statistics: StatisticsEntity)

    /** The statistics for their screen, emitted again on every change; `null` while they are not saved. */
    @Query("SELECT * FROM statistics WHERE `key` = :key")
    fun observeStatistics(key: String): Flow<StatisticsEntity?>

    /** Drops the statistics whose freshness (`item:` + key in `list_state`) was pruned. */
    @Query("DELETE FROM statistics WHERE 'item:' || `key` NOT IN (SELECT listKey FROM list_state)")
    suspend fun deleteStatisticsWithoutState()

    /** Empties the table when the session ends. */
    @Query("DELETE FROM statistics")
    suspend fun deleteAllStatistics()
}