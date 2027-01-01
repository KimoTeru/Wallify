package org.kimoteru.wallify.core.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.serialization.json.Json
import org.kimoteru.wallify.core.data.session.AccountChanges
import org.kimoteru.wallify.core.data.session.SavedUserData
import org.kimoteru.wallify.core.data.session.SessionDataCleaner
import org.kimoteru.wallify.core.data.session.SessionExpiryHandler
import org.kimoteru.wallify.core.data.session.SessionHeadersSynchronizer
import org.kimoteru.wallify.core.domain.repository.SessionRepository
import org.kimoteru.wallify.core.domain.repository.UserSettingsRepository
import org.kimoteru.wallify.core.network.headers.HeadersCollectorRepository
import org.kimoteru.wallify.core.network.session.SessionExpiryCollector
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Singleton

/** Only what cannot carry an annotation is provided here: third-party types and classes started with Koin. */
@Module
@Configuration
@ComponentScan("org.kimoteru.wallify.core.data")
class DataModule {
    /** A field added to a saved value later and a choice removed from an `enum` do not break an old one. */
    @Singleton
    fun json(): Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }

    /** Started with Koin, so the first request already goes with the saved token. */
    @Singleton(createdAtStart = true)
    fun sessionHeadersSynchronizer(
        session: SessionRepository,
        settings: UserSettingsRepository,
        headersCollector: HeadersCollectorRepository,
        scope: CoroutineScope
    ): SessionHeadersSynchronizer = SessionHeadersSynchronizer(
        session = session,
        settings = settings,
        headersCollector = headersCollector,
        scope = scope
    ).also { it.start() }

    /** Started with Koin: any request may be the first to be rejected. */
    @Singleton(createdAtStart = true)
    fun sessionExpiryHandler(
        headersCollector: HeadersCollectorRepository,
        sessionExpiry: SessionExpiryCollector,
        session: SessionRepository,
        scope: CoroutineScope
    ): SessionExpiryHandler = SessionExpiryHandler(
        headersCollector = headersCollector,
        sessionExpiry = sessionExpiry,
        session = session,
        scope = scope
    ).also { it.start() }

    /** Started with Koin, so a wipe that was interrupted is finished at the next start. */
    @Singleton(createdAtStart = true)
    fun sessionDataCleaner(
        session: SessionRepository,
        savedData: SavedUserData,
        changes: AccountChanges,
        scope: CoroutineScope
    ): SessionDataCleaner = SessionDataCleaner(
        session = session,
        savedData = savedData,
        changes = changes,
        scope = scope
    ).also { it.start() }
}