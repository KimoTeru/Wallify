package org.kimoteru.wallify.core.platform.managers.files

import org.kimoteru.wallify.core.common.response.Response

/** The place where the user looks for downloaded photos: the downloads folder of a computer, the gallery of a phone. */
interface PhotoFileStore {

    val canReveal: Boolean

    /**
     * Copies the ready JPEG [filePath] there under [fileName]; a file with this name is never overwritten. Returns the
     * location for the other calls.
     */
    suspend fun save(filePath: String, fileName: String): Response<String>

    /** Location of the file saved under [fileName], `null` if there is none: a photo is not downloaded twice. */
    suspend fun find(fileName: String): String?

    suspend fun exists(location: String): Boolean

    suspend fun open(location: String): Response<Unit>

    /** Only where [canReveal]. */
    suspend fun reveal(location: String): Response<Unit>
}