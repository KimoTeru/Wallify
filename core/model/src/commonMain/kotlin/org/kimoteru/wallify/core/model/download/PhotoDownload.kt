package org.kimoteru.wallify.core.model.download

import kotlinx.serialization.Serializable
import org.kimoteru.wallify.core.model.photo.ImageQuality

/**
 * A photo the user downloads or has downloaded. The same photo in another [quality] is another file, so [id] is made
 * of both. [totalBytes] is `null` while the server has not told the weight. [location] is where the saved file is: a
 * path or, on Android, an address in the gallery.
 */
@Serializable
data class PhotoDownload(
    val id: String,
    val photoId: String,
    val author: String,
    val previewUrl: String,
    val quality: ImageQuality,
    val status: DownloadStatus = DownloadStatus.Waiting,
    val receivedBytes: Long = 0L,
    val totalBytes: Long? = null,
    val location: String? = null
) {
    /** The file is still on its way, so the same download is not started twice. */
    val isActive: Boolean
        get() = status == DownloadStatus.Waiting || status == DownloadStatus.Running

    /** 0…1, `null` while the weight is unknown. */
    val progress: Float?
        get() = totalBytes?.takeIf { it > 0L }?.let { total -> (receivedBytes / total.toFloat()).coerceIn(0f, 1f) }

    companion object {
        /** The key one photo in one quality is known by. */
        fun idOf(photoId: String, quality: ImageQuality): String = "$photoId-$quality"
    }
}

/** How far a download got, shown in the list of downloads. */
@Serializable
enum class DownloadStatus { Waiting, Running, Done, Failed }