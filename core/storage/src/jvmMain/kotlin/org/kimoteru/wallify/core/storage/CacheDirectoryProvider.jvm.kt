package org.kimoteru.wallify.core.storage

import okio.Path
import okio.Path.Companion.toPath
import org.kimoteru.wallify.core.common.files.appDirectory
import org.koin.core.annotation.Singleton

@Singleton
actual class CacheDirectoryProvider {
    actual fun directory(): Path {
        val directory = appDirectory().resolve(CACHE_DIRECTORY_NAME)
        directory.mkdirs()
        return directory.absolutePath.toPath()
    }

    private companion object {
        const val CACHE_DIRECTORY_NAME = "wallify-cache"
    }
}