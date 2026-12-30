package org.kimoteru.wallify.core.data.window

import org.kimoteru.wallify.core.model.window.WindowGeometry

/** The saved place and size of the desktop window. */
interface WindowStateLocalDataSource {
    /** `null` before the window was ever closed. */
    suspend fun read(): WindowGeometry?

    /** Remembers the window for the next start. */
    suspend fun write(geometry: WindowGeometry)
}