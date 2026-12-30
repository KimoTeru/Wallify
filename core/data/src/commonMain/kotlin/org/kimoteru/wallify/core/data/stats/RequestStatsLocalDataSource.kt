package org.kimoteru.wallify.core.data.stats

import org.kimoteru.wallify.core.model.stats.RequestStats

/** The request counters as saved on the device. */
interface RequestStatsLocalDataSource {
    /** The saved counters. */
    suspend fun read(): RequestStats

    /** Saves the counters over the old ones. */
    suspend fun write(stats: RequestStats)
}