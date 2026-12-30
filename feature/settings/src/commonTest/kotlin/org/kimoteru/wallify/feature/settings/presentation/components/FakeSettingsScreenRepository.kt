package org.kimoteru.wallify.feature.settings.presentation.components

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.model.stats.DailyRequests
import org.kimoteru.wallify.core.model.stats.RequestStats
import org.kimoteru.wallify.core.model.user.User
import org.kimoteru.wallify.core.testing.fake.FakeAuthRepository
import org.kimoteru.wallify.core.testing.fake.FakeRequestStatsRepository
import org.kimoteru.wallify.core.testing.fake.FakeUserRepository
import org.kimoteru.wallify.core.testing.fake.FakeUserSettingsRepository
import org.kimoteru.wallify.feature.settings.domain.SettingsScreenRepository

/** The data of the screen over the shared fakes, which the test fills and reads. */
class FakeSettingsScreenRepository(
    private val auth: FakeAuthRepository,
    private val user: FakeUserRepository,
    private val saved: FakeUserSettingsRepository,
    private val stats: FakeRequestStatsRepository
) : SettingsScreenRepository {

    override val currentUser: StateFlow<User?>
        get() = user.currentUser

    override val settings: Flow<UserSettings>
        get() = saved.observe()

    override val requestStats: StateFlow<RequestStats>
        get() = stats.stats

    override fun getRequestDays(stats: RequestStats, days: Int): List<DailyRequests> =
        this.stats.lastDays(stats, days)

    override suspend fun updateSettings(change: (UserSettings) -> UserSettings): Response<UserSettings> =
        saved.update(change)

    override suspend fun resetRequestStats(): Response<Unit> = stats.reset()

    override suspend fun signOut() = auth.signOut()
}