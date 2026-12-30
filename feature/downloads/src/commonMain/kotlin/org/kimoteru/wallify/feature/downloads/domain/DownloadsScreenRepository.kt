package org.kimoteru.wallify.feature.downloads.domain

import kotlinx.coroutines.flow.StateFlow
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.download.PhotoDownload

/** Data of the downloads screen: the list of the downloads and what can be done with one of them. */
interface DownloadsScreenRepository {

    /** The downloads of the app, the last started first. */
    val downloads: StateFlow<List<PhotoDownload>>

    /** The system can show a saved file in its folder. */
    val canReveal: Boolean

    /** Opens the saved file; an error when the user has deleted it. */
    suspend fun open(id: String): Response<Unit>

    /** Shows the saved file in its folder; an error when the user has deleted it. */
    suspend fun reveal(id: String): Response<Unit>

    /** Downloads a failed photo again. */
    fun retry(id: String)

    /** Stops the download and takes it off the list, a saved file stays. */
    fun remove(id: String)

    /** Takes everything that has ended off the list. */
    fun removeEnded()
}