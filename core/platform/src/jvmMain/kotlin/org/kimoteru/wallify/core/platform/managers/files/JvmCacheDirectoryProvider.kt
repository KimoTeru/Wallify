package org.kimoteru.wallify.core.platform.managers.files

import okio.Path
import okio.Path.Companion.toPath
import org.kimoteru.wallify.core.common.files.appDirectory
import org.koin.core.annotation.Singleton

@Singleton
class JvmCacheDirectoryProvider : CacheDirectoryProvider {

    override fun directory(): Path {
        val directory = appDirectory().resolve(CACHE_DIRECTORY_NAME)
        directory.mkdirs()
        return directory.absolutePath.toPath()
    }

    private companion object {

        /** Files downloaded earlier stay under this name. */
        const val CACHE_DIRECTORY_NAME = "wallify-cache"
    }
}