package org.kimoteru.wallify.feature.settings.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.model.stats.DailyRequests
import org.kimoteru.wallify.core.model.stats.RequestStats
import org.kimoteru.wallify.core.model.user.User

/** Data of the settings screen: the signed-in user, the user's settings and the numbers of the app's requests. */
interface SettingsScreenRepository {

    /** The signed-in user; `null` while there is none. */
    val currentUser: StateFlow<User?>

    /** The saved settings and every change of them. */
    val settings: Flow<UserSettings>

    /** The counted requests to the backend. */
    val requestStats: StateFlow<RequestStats>

    /** Requests of [stats] per local day for [days] days that end today, the oldest first. */
    fun getRequestDays(stats: RequestStats, days: Int): List<DailyRequests>

    /** Applies [change] to the saved settings. */
    suspend fun updateSettings(change: (UserSettings) -> UserSettings): Response<UserSettings>

    /** Sets every counter of the requests to zero. */
    suspend fun resetRequestStats(): Response<Unit>

    /** Ends the session of the user. */
    suspend fun signOut()
}