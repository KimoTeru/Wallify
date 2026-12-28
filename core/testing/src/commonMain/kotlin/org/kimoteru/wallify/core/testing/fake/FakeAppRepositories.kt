package org.kimoteru.wallify.core.testing.fake

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.domain.repository.AuthRepository
import org.kimoteru.wallify.core.domain.repository.ConnectivityRepository
import org.kimoteru.wallify.core.domain.repository.RequestStatsRepository
import org.kimoteru.wallify.core.domain.repository.SessionRepository
import org.kimoteru.wallify.core.domain.repository.UserSettingsRepository
import org.kimoteru.wallify.core.domain.repository.WindowStateRepository
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.model.stats.DailyRequests
import org.kimoteru.wallify.core.model.stats.RequestStats
import org.kimoteru.wallify.core.model.window.WindowGeometry

/** Sign-in without a browser. */
class FakeAuthRepository : AuthRepository {
    /** What the session tells, repeats included; silent until the first value, like a session still being read. */
    val session = MutableSharedFlow<Boolean>(replay = 1)

    /** Answer of the sign-in instead of an immediate success. */
    var answer: (suspend () -> Response<Boolean>)? = null

    var signInCalls = 0
    var signOutCalls = 0

    override val isSignedIn: Flow<Boolean> = session

    override suspend fun signIn(): Response<Boolean> {
        signInCalls++
        answer?.let { return it() }

        session.emit(true)
        return Response.Success(true)
    }

    override suspend fun signOut() {
        signOutCalls++
        session.emit(false)
    }
}

class FakeSessionRepository(token: String? = null) : SessionRepository {
    override val authToken = MutableStateFlow(token)

    override suspend fun updateAuthToken(token: String?) {
        authToken.value = token
    }

    override suspend fun clear() {
        authToken.value = null
    }
}

class FakeConnectivityRepository : ConnectivityRepository {
    override val isOnline = MutableStateFlow(true)
    var isStarted = false

    override fun start() {
        isStarted = true
    }

    override fun stop() {
        isStarted = false
    }
}

class FakeUserSettingsRepository(settings: UserSettings = UserSettings.Default) : UserSettingsRepository {
    val settings = MutableStateFlow(settings)

    /** Failure of every save; `null` saves. */
    var error: ResponseError? = null

    override fun observe(): Flow<UserSettings> = settings

    override suspend fun get(): Response<UserSettings> = Response.Success(settings.value)

    override suspend fun update(change: (UserSettings) -> UserSettings): Response<UserSettings> =
        error?.let { Response.Error(it) }
            ?: Response.Success(change(settings.value).also { settings.value = it })
}

class FakeRequestStatsRepository(stats: RequestStats = RequestStats.Empty) : RequestStatsRepository {
    override val stats = MutableStateFlow(stats)
    var days: List<DailyRequests> = emptyList()

    override fun lastDays(stats: RequestStats, days: Int): List<DailyRequests> = this.days

    /** The rate limit stays: it belongs to the backend. */
    override suspend fun reset(): Response<Unit> {
        stats.value = RequestStats(rateLimit = stats.value.rateLimit)
        return Response.Success(Unit)
    }
}

class FakeWindowStateRepository(geometry: WindowGeometry? = null) : WindowStateRepository {
    var geometry: WindowGeometry? = geometry
        private set

    override suspend fun get(): Response<WindowGeometry?> = Response.Success(geometry)

    override suspend fun save(geometry: WindowGeometry): Response<Unit> {
        this.geometry = geometry
        return Response.Success(Unit)
    }
}