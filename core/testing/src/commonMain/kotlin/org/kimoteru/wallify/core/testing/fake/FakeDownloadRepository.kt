package org.kimoteru.wallify.core.testing.fake

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.domain.repository.DownloadRepository
import org.kimoteru.wallify.core.domain.repository.DownloadResult
import org.kimoteru.wallify.core.model.download.DownloadStatus
import org.kimoteru.wallify.core.model.download.PhotoDownload
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo

/** A list without a network: a started photo waits until the test [change]s it. */
class FakeDownloadRepository(
    downloads: List<PhotoDownload> = emptyList(),
    override var canReveal: Boolean = true
) : DownloadRepository {
    override val downloads = MutableStateFlow(downloads)
    override val results = MutableSharedFlow<DownloadResult>(extraBufferCapacity = 1)

    /** Downloads whose file was opened. */
    val opened = mutableListOf<String>()

    /** Downloads whose file was shown in its folder. */
    val revealed = mutableListOf<String>()

    /** Answers instead of the saved original: another answer, a download that goes on, `null` for a removed one. */
    var originalAnswer: (suspend (onProgress: (Float) -> Unit) -> Response<String>?)? = null

    /** The user has deleted the saved files. */
    var hasLostFiles = false

    /** Moves one download on, as the data layer would: progress, an end, a failure. */
    fun change(id: String, change: PhotoDownload.() -> PhotoDownload) {
        downloads.update { allDownloads -> allDownloads.map { if (it.id == id) it.change() else it } }
    }

    override fun start(photo: Photo, quality: ImageQuality) {
        val download = PhotoDownload(
            id = PhotoDownload.idOf(photo.id, quality),
            photoId = photo.id,
            author = photo.user?.name.orEmpty(),
            previewUrl = photo.urls.small,
            quality = quality
        )
        downloads.update { allDownloads -> listOf(download) + allDownloads.filterNot { it.id == download.id } }
    }

    override suspend fun getOriginal(photo: Photo, onProgress: (Float) -> Unit): Response<String>? {
        originalAnswer?.let { answer -> return answer(onProgress) }
        return Response.Success("/photos/${photo.id}")
    }

    override fun retry(id: String) = change(id) { copy(status = DownloadStatus.Waiting) }

    override fun remove(id: String) {
        downloads.update { allDownloads -> allDownloads.filterNot { it.id == id } }
    }

    override fun removeEnded() {
        downloads.update { allDownloads -> allDownloads.filter { it.isActive } }
    }

    override suspend fun clear() {
        downloads.value = emptyList()
    }

    override suspend fun open(id: String): Response<Unit> = withFile { opened += id }

    override suspend fun reveal(id: String): Response<Unit> = withFile { revealed += id }

    /** Runs [action] on a saved file, or fails when the files are gone. */
    private fun withFile(action: () -> Unit): Response<Unit> {
        return if (hasLostFiles) {
            Response.Error(ResponseError("The file is gone"))
        } else {
            action()
            Response.Success(Unit)
        }
    }
}