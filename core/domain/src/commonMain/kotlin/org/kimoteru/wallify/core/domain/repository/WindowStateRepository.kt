package org.kimoteru.wallify.core.domain.repository

import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.window.WindowGeometry

interface WindowStateRepository {
    /** `null` when the geometry was never saved. */
    suspend fun get(): Response<WindowGeometry?>

    suspend fun save(geometry: WindowGeometry): Response<Unit>
}