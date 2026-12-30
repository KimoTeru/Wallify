package org.kimoteru.wallify.feature.downloads.domain

import kotlinx.coroutines.flow.StateFlow
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.download.PhotoDownload

interface DownloadsScreenRepository {

    /** The last started first. */
    val downloads: StateFlow<List<PhotoDownload>>

    val canReveal: Boolean

    /** An error when the user has deleted the file. */
    suspend fun open(id: String): Response<Unit>

    /** An error when the user has deleted the file. */
    suspend fun reveal(id: String): Response<Unit>

    fun retry(id: String)

    /** Stops the download and takes it off the list, a saved file stays. */
    fun remove(id: String)

    fun removeEnded()
}