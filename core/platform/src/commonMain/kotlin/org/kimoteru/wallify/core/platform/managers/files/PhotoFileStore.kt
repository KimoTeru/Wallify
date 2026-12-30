package org.kimoteru.wallify.core.platform.managers.files

import org.kimoteru.wallify.core.common.response.Response

/** The place where the user looks for downloaded photos: the downloads folder of a computer, the gallery of a phone. */
interface PhotoFileStore {

    /** The system can show a file in its folder. */
    val canReveal: Boolean

    /**
     * Copies the ready JPEG [filePath] there under [fileName]; a file with this name is never overwritten. Returns the
     * location for the other calls.
     */
    suspend fun save(filePath: String, fileName: String): Response<String>

    /** Location of the file saved under [fileName], `null` if there is none: a photo is not downloaded twice. */
    suspend fun find(fileName: String): String?

    /** `false` once the user has deleted the file. */
    suspend fun exists(location: String): Boolean

    /** Opens the saved file in the viewer of the system. */
    suspend fun open(location: String): Response<Unit>

    /** Shows the saved file in its folder, where [canReveal]. */
    suspend fun reveal(location: String): Response<Unit>
}