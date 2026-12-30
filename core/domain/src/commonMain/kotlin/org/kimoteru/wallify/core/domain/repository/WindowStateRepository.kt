package org.kimoteru.wallify.core.domain.repository

import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.window.WindowGeometry

/** Keeps the geometry of the desktop window between launches. */
interface WindowStateRepository {
    /** `null` when the geometry was never saved. */
    suspend fun get(): Response<WindowGeometry?>

    /** Remembers the geometry for the next launch. */
    suspend fun save(geometry: WindowGeometry): Response<Unit>
}