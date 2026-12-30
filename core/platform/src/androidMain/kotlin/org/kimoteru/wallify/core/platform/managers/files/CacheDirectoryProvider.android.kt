package org.kimoteru.wallify.core.platform.managers.files

import android.content.Context
import java.io.File
import okio.Path
import okio.Path.Companion.toPath
import org.koin.core.annotation.Singleton

/** Keeps downloaded files in the cache of the app, which the system may empty. */
@Singleton
actual class CacheDirectoryProvider(

    /** Gives the cache directory of the app. */
    private val context: Context
) {

    /** The path to write into; the directory is made when it is not there. */
    actual fun directory(): Path {
        val directory = File(context.cacheDir, CACHE_DIRECTORY_NAME)
        directory.mkdirs()
        return directory.absolutePath.toPath()
    }

    /** Constants of the directory. */
    private companion object {

        /** Name of the directory; files downloaded earlier stay under it. */
        const val CACHE_DIRECTORY_NAME = "wallify-cache"
    }
}