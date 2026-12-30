package org.kimoteru.wallify.core.platform.managers.files

import android.content.Context
import java.io.File
import okio.Path
import okio.Path.Companion.toPath
import org.koin.core.annotation.Singleton

/** Keeps downloaded files in the cache of the app, which the system may empty. */
@Singleton
class AndroidCacheDirectoryProvider(
    private val context: Context
) : CacheDirectoryProvider {

    override fun directory(): Path {
        val directory = File(context.cacheDir, CACHE_DIRECTORY_NAME)
        directory.mkdirs()
        return directory.absolutePath.toPath()
    }

    private companion object {

        /** Files downloaded earlier stay under this name. */
        const val CACHE_DIRECTORY_NAME = "wallify-cache"
    }
}