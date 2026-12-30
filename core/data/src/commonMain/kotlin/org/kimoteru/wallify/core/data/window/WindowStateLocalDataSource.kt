package org.kimoteru.wallify.core.data.window

import org.kimoteru.wallify.core.model.window.WindowGeometry

interface WindowStateLocalDataSource {
    /** `null` before the window was ever closed. */
    suspend fun read(): WindowGeometry?

    suspend fun write(geometry: WindowGeometry)
}