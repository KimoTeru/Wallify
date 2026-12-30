package org.kimoteru.wallify.core.data.session

import org.kimoteru.wallify.core.domain.repository.ConnectivityRepository
import org.kimoteru.wallify.core.domain.repository.SessionRepository
import org.kimoteru.wallify.core.network.headers.HeadersCollectorRepository
import org.koin.core.annotation.Factory

/** What tells when the signed-in user has to be loaded or erased. */
@Factory
class SessionSignals(
    /** The token the HTTP client sends now. */
    val headersCollector: HeadersCollectorRepository,
    /** The stored token. */
    val session: SessionRepository,
    /** A returned connection repeats a failed load. */
    val connectivityRepository: ConnectivityRepository
)