package org.kimoteru.wallify.core.platform.managers.files

import okio.Path

/** The directory of the app where downloaded files are kept, its own on each platform. */
expect class CacheDirectoryProvider {

    /** The path to write into; the directory is made when it is not there. */
    fun directory(): Path
}