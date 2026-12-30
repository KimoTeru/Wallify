package org.kimoteru.wallify.core.data.cache

import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import kotlin.time.Duration.Companion.hours
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.kimoteru.wallify.core.datastore.prefs.DataStorePrefs
import org.kimoteru.wallify.core.platform.time.TimeProvider
import org.koin.core.annotation.Singleton

/**
 * What the app may ask the backend for by itself: [HOURLY_LIMIT] requests in a clock hour, the window of the backend.
 * The demo key allows 50 an hour for everything, and the rest of them is for what the user does: opens a photo,
 * searches, scrolls, pulls a list to refresh.
 *
 * A refresh of data that is saved but old asks [tryTake] and is skipped without a place: the saved data is on screen
 * anyway. The first load of something never saved cannot be skipped, so it only counts ([take]) and leaves less for
 * the background. The counter is saved, or every start of the app would begin the hour anew.
 */
@Singleton
class RequestBudget(
    private val preferences: DataStorePrefs,
    private val time: TimeProvider
) {
    /** One count at a time, or two loads would take the same place. */
    private val mutex = Mutex()

    /** Takes one place of this hour; `false` when none is left. */
    suspend fun tryTake(): Boolean = mutex.withLock {
        val used = usedThisHour()
        if (used >= HOURLY_LIMIT) return@withLock false
        save(used + 1)
        true
    }

    /** Counts a request that is sent in any case. */
    suspend fun take() = mutex.withLock { save(usedThisHour() + 1) }

    /** Places taken in this clock hour; a count of an earlier hour is forgotten. */
    private suspend fun usedThisHour(): Int =
        if (preferences.get(hourKey, NO_HOUR) == currentHour()) preferences.get(usedKey, 0) else 0

    // A failing write must not stop a request: the worst it costs is one more of them.
    private suspend fun save(used: Int) {
        ignoringFailure {
            preferences.save(hourKey, currentHour())
            preferences.save(usedKey, used)
        }
    }

    /** The number of the clock hour now. */
    private fun currentHour(): Long = time.nowEpochMillis() / 1.hours.inWholeMilliseconds

    /** The limit and where the count is kept. */
    private companion object {
        /** Requests the app may send by itself in an hour. */
        const val HOURLY_LIMIT = 5

        /** Stands for "nothing counted yet". */
        const val NO_HOUR = -1L

        /** Where the clock hour of the count is saved, so a restart of the app does not give the limit anew. */
        val hourKey = longPreferencesKey("request_budget_hour")

        /** Where the number of requests of that hour is saved. */
        val usedKey = intPreferencesKey("request_budget_used")
    }
}