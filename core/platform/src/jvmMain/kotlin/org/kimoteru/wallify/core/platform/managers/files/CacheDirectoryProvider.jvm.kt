package org.kimoteru.wallify.core.platform.managers.files

import okio.Path
import okio.Path.Companion.toPath
import org.kimoteru.wallify.core.common.files.appDirectory
import org.koin.core.annotation.Singleton

/** Keeps downloaded files inside the directory of the Desktop app. */
@Singleton
actual class CacheDirectoryProvider {

    /** The path to write into; the directory is made when it is not there. */
    actual fun directory(): Path {
        val directory = appDirectory().resolve(CACHE_DIRECTORY_NAME)
        directory.mkdirs()
        return directory.absolutePath.toPath()
    }

    /** Constants of the directory. */
    private companion object {

        /** Name of the directory; files downloaded earlier stay under it. */
        const val CACHE_DIRECTORY_NAME = "wallify-cache"
    }
}