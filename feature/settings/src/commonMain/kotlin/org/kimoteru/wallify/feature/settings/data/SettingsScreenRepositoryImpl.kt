package org.kimoteru.wallify.feature.settings.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.domain.repository.AuthRepository
import org.kimoteru.wallify.core.domain.repository.RequestStatsRepository
import org.kimoteru.wallify.core.domain.repository.UserRepository
import org.kimoteru.wallify.core.domain.repository.UserSettingsRepository
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.model.stats.DailyRequests
import org.kimoteru.wallify.core.model.stats.RequestStats
import org.kimoteru.wallify.core.model.user.User
import org.kimoteru.wallify.feature.settings.domain.SettingsScreenRepository
import org.koin.core.annotation.Factory

/** The settings screen over the shared repositories of the account, the settings and the request numbers. */
@Factory
internal class SettingsScreenRepositoryImpl(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val settingsRepository: UserSettingsRepository,
    private val requestStatsRepository: RequestStatsRepository
) : SettingsScreenRepository {

    override val currentUser: StateFlow<User?>
        get() = userRepository.currentUser

    override val settings: Flow<UserSettings>
        get() = settingsRepository.observe()

    override val requestStats: StateFlow<RequestStats>
        get() = requestStatsRepository.stats

    override fun getRequestDays(stats: RequestStats, days: Int): List<DailyRequests> =
        requestStatsRepository.lastDays(stats, days)

    override suspend fun updateSettings(change: (UserSettings) -> UserSettings): Response<UserSettings> =
        settingsRepository.update(change)

    override suspend fun resetRequestStats(): Response<Unit> = requestStatsRepository.reset()

    override suspend fun signOut() = authRepository.signOut()
}