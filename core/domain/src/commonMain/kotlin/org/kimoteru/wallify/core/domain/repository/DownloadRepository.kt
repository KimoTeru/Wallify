package org.kimoteru.wallify.core.domain.repository

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.model.download.PhotoDownload
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo

/**
 * The downloads go on while the user walks over the screens; the list is kept on the device, and a download the closed
 * app has not finished is a failed one, ready to be repeated.
 */
interface DownloadRepository {

    /** The last started first. */
    val downloads: StateFlow<List<PhotoDownload>>

    val results: SharedFlow<DownloadResult>

    val canReveal: Boolean

    /** A photo that is in the queue already is not taken twice. */
    fun start(photo: Photo, quality: ImageQuality)

    /**
     * Location of the original of [photo] on this device. A saved file is taken as it is, even if the list has
     * forgotten it; otherwise the photo is downloaded like by [start], only [results] says nothing of it: the caller
     * tells the user himself. [onProgress] gets 0…1. Returns `null` when the user has taken the download off the list.
     */
    suspend fun getOriginal(photo: Photo, onProgress: (Float) -> Unit): Response<String>?

    fun retry(id: String)

    /** Stops a download and takes it off the list. A saved file stays where it is. */
    fun remove(id: String)

    fun removeEnded()

    /** Stops everything and forgets the list: the session is over. The saved files belong to the user and stay. */
    suspend fun clear()

    /** If the user has deleted the saved file, the download becomes a failed one. */
    suspend fun open(id: String): Response<Unit>

    suspend fun reveal(id: String): Response<Unit>
}

sealed interface DownloadResult {
    val download: PhotoDownload

    data class Saved(override val download: PhotoDownload) : DownloadResult

    data class Failed(override val download: PhotoDownload, val error: ResponseError) : DownloadResult
}