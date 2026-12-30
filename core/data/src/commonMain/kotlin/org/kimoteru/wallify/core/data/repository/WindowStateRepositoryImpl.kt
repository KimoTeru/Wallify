package org.kimoteru.wallify.core.data.repository

import kotlinx.coroutines.withContext
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.responseOf
import org.kimoteru.wallify.core.data.window.WindowStateLocalDataSource
import org.kimoteru.wallify.core.domain.repository.WindowStateRepository
import org.kimoteru.wallify.core.model.window.WindowGeometry
import org.koin.core.annotation.Singleton

/** [WindowStateRepository] over the saved window. */
@Singleton
class WindowStateRepositoryImpl(
    private val local: WindowStateLocalDataSource,
    private val dispatchers: AppDispatchers
) : WindowStateRepository {

    /** One after another: the last size before the window closes must not be overwritten by one asked for before it. */
    private val writes = dispatchers.io.limitedParallelism(1)

    override suspend fun get(): Response<WindowGeometry?> = withContext(dispatchers.io) {
        responseOf { local.read() }
    }

    override suspend fun save(geometry: WindowGeometry): Response<Unit> = withContext(writes) {
        responseOf { local.write(geometry) }
    }
}