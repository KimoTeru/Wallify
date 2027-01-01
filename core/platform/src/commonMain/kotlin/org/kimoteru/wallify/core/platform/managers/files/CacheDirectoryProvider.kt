package org.kimoteru.wallify.core.platform.managers.files

import okio.Path

interface CacheDirectoryProvider {

    /** The directory is made when it is not there. */
    fun directory(): Path
}