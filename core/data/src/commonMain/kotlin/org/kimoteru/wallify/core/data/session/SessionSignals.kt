package org.kimoteru.wallify.core.data.session

import org.kimoteru.wallify.core.domain.repository.ConnectivityRepository
import org.kimoteru.wallify.core.domain.repository.SessionRepository
import org.kimoteru.wallify.core.network.headers.HeadersCollectorRepository
import org.koin.core.annotation.Factory

@Factory
class SessionSignals(
    val headersCollector: HeadersCollectorRepository,
    val session: SessionRepository,
    val connectivityRepository: ConnectivityRepository
)