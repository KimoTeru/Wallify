package org.kimoteru.wallify.core.data.repository

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.common.response.flatMap
import org.kimoteru.wallify.core.common.response.getOrNull
import org.kimoteru.wallify.core.common.response.responseOf
import org.kimoteru.wallify.core.data.download.DownloadHistoryDataSource
import org.kimoteru.wallify.core.data.download.FileDownloader
import org.kimoteru.wallify.core.data.remote.PhotoRemoteDataSource
import org.kimoteru.wallify.core.domain.repository.DownloadRepository
import org.kimoteru.wallify.core.domain.repository.DownloadResult
import org.kimoteru.wallify.core.model.download.DownloadStatus
import org.kimoteru.wallify.core.model.download.PhotoDownload
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.platform.managers.files.PhotoFileStore
import org.koin.core.annotation.Singleton

/**
 * One [StateFlow] is the truth. A download reports itself to the backend (its rule, one request each), goes to a
 * temporary file and only a whole file is handed to the user ([PhotoFileStore]). No more than [PARALLEL_DOWNLOADS] run
 * at once, the others wait. It works in the scope of the app: leaving the screen does not stop it.
 *
 * shortcut: a started download has its own job and no answer, so [getOriginal] waits for it on the list; [errors] and
 * [silent] are what the list does not carry.
 */
@Singleton
class DownloadRepositoryImpl(
    private val photoRemoteDataSource: PhotoRemoteDataSource,
    private val fileDownloader: FileDownloader,
    private val fileStore: PhotoFileStore,
    private val history: DownloadHistoryDataSource,
    private val dispatchers: AppDispatchers,
    private val scope: CoroutineScope
) : DownloadRepository {

    override val downloads: StateFlow<List<PhotoDownload>>
        field = MutableStateFlow(emptyList())

    override val results: SharedFlow<DownloadResult>
        field = MutableSharedFlow(extraBufferCapacity = RESULTS_BUFFER, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    override val canReveal: Boolean
        get() = fileStore.canReveal

    private val loaded = CompletableDeferred<Unit>()
    private val permits = Semaphore(PARALLEL_DOWNLOADS)
    private val jobs = MutableStateFlow<Map<String, Job>>(emptyMap())

    /** Why the last tries have failed, by the id of the download. */
    private val errors = MutableStateFlow<Map<String, ResponseError>>(emptyMap())

    /** The running downloads whose end is told by the one who has asked for them. */
    private val silent = MutableStateFlow<Set<String>>(emptySet())

    init {
        scope.launch(dispatchers.io) {
            val saved = responseOf { history.read() }.getOrNull().orEmpty()
            // A photo started before the list was read is newer than its saved line.
            downloads.update { current -> current + saved.filter { old -> current.none { it.id == old.id } } }
            loaded.complete(Unit)

            downloads
                .map { list -> list.take(HISTORY_SIZE).map { download -> download.toSaved() } }
                .distinctUntilChanged()
                .collect { list -> responseOf { history.write(list) } }
        }
    }

    override fun start(photo: Photo, quality: ImageQuality) = enqueue(photo.toDownload(quality))

    override suspend fun getOriginal(photo: Photo, onProgress: (Float) -> Unit): Response<String>? {
        loaded.await()

        val original = photo.toDownload(ImageQuality.Original)
        val known = downloads.value.find { it.id == original.id }
        val saved = known?.location?.takeIf { fileStore.exists(it) } ?: fileStore.find(original.fileName())
        if (saved != null) return Response.Success(saved)

        // The user who has started it himself is told of its end as usual.
        if (known?.isActive != true) silent.update { it + original.id }
        enqueue(original)

        val ended = downloads
            .map { list -> list.find { it.id == original.id } }
            .onEach { download -> download?.progress?.let(onProgress) }
            .first { download -> download?.isActive != true }
            ?: return null

        return ended.location?.let { location -> Response.Success(location) }
            ?: Response.Error(errors.value[original.id] ?: ResponseError("The photo was not saved"))
    }

    override fun retry(id: String) {
        downloads.value.find { it.id == id }?.let { failed ->
            enqueue(
                failed.copy(status = DownloadStatus.Waiting, receivedBytes = 0L, totalBytes = null, location = null)
            )
        }
    }

    override fun remove(id: String) {
        downloads.update { list -> list.filterNot { it.id == id } }
        silent.update { it - id }
        jobs.value[id]?.cancel()
    }

    override fun removeEnded() {
        downloads.update { list -> list.filter { it.isActive } }
    }

    /** Not before the saved list is read, or it would come back after the wipe. */
    override suspend fun clear() {
        loaded.await()
        downloads.value = emptyList()
        silent.value = emptySet()
        jobs.value.values.forEach { job -> job.cancel() }
    }

    override suspend fun open(id: String): Response<Unit> = withFile(id) { location -> fileStore.open(location) }

    override suspend fun reveal(id: String): Response<Unit> = withFile(id) { location -> fileStore.reveal(location) }

    private suspend fun withFile(id: String, action: suspend (location: String) -> Response<Unit>): Response<Unit> {
        val location = downloads.value.find { it.id == id }?.location
        if (location != null && fileStore.exists(location)) return action(location)

        change(id) { copy(status = DownloadStatus.Failed, location = null) }
        return Response.Error(ResponseError("The file is gone"))
    }

    private fun enqueue(download: PhotoDownload) {
        val previous = downloads.getAndUpdate { list ->
            if (list.any { it.id == download.id && it.isActive }) {
                list
            } else {
                listOf(download) + list.filterNot { it.id == download.id }
            }
        }
        if (previous.any { it.id == download.id && it.isActive }) return

        // Lazy, so the job is known before it runs: `remove` right after the start finds what to stop.
        val job = scope.launch(dispatchers.io, start = CoroutineStart.LAZY) { run(download) }
        jobs.update { it + (download.id to job) }
        job.start()
    }

    private suspend fun run(download: PhotoDownload) {
        val self = currentCoroutineContext().job

        try {
            val saved = permits.withPermit {
                change(download.id) { copy(status = DownloadStatus.Running) }
                save(download)
            }

            when (saved) {
                is Response.Success -> finish(download.id, status = DownloadStatus.Done, location = saved.data) {
                    DownloadResult.Saved(it)
                }
                is Response.Error -> {
                    errors.update { it + (download.id to saved.errorData) }
                    finish(download.id, status = DownloadStatus.Failed, location = null) {
                        DownloadResult.Failed(it, saved.errorData)
                    }
                }
            }
        } finally {
            // The same photo may have been started again after this job was cancelled.
            jobs.update { if (it[download.id] === self) it - download.id else it }
        }
    }

    /** Returns the location of the saved file. The copy in the cache is not needed any more, whole or not. */
    private suspend fun save(download: PhotoDownload): Response<String> =
        photoRemoteDataSource.trackDownload(id = download.photoId, quality = download.quality).flatMap { url ->
            fileDownloader
                .getOrDownload(url = url, name = download.id) { received, total ->
                    showProgress(download.id, received = received, total = total)
                }
                .flatMap { path -> fileStore.save(filePath = path.toString(), fileName = download.fileName()) }
                .also { fileDownloader.delete(name = download.id, url = url) }
        }

    /** Hundreds of parts come in a second; the screens need to know only of whole percents. */
    private fun showProgress(id: String, received: Long, total: Long?) {
        downloads.update { list ->
            list.map { old ->
                if (old.id != id) return@map old

                val next = old.copy(receivedBytes = received, totalBytes = total)
                if (next.percent() == old.percent() && old.totalBytes == total && received != total) old else next
            }
        }
    }

    private fun PhotoDownload.percent(): Long =
        progress?.let { (it * PERCENTS).toLong() } ?: (receivedBytes / UNKNOWN_WEIGHT_STEP)

    /** A download removed at its last moment tells nobody that it has ended, a [silent] one is told of by others. */
    private suspend fun finish(
        id: String,
        status: DownloadStatus,
        location: String?,
        toResult: (PhotoDownload) -> DownloadResult
    ) {
        val isSilent = id in silent.getAndUpdate { it - id }
        change(id) { copy(status = status, location = location) }
        if (isSilent) return

        downloads.value.find { it.id == id }?.let { ended -> results.emit(toResult(ended)) }
    }

    private fun change(id: String, change: PhotoDownload.() -> PhotoDownload) {
        downloads.update { list -> list.map { if (it.id == id) it.change() else it } }
    }

    /** What the closed app has not finished is a failed download after its start; progress is not worth a write. */
    private fun PhotoDownload.toSaved(): PhotoDownload =
        if (isActive) copy(status = DownloadStatus.Failed, receivedBytes = 0L, totalBytes = null) else this

    private fun Photo.toDownload(quality: ImageQuality) = PhotoDownload(
        id = PhotoDownload.idOf(id, quality),
        photoId = id,
        author = user?.name.orEmpty(),
        previewUrl = urls.small,
        quality = quality
    )

    /**
     * `Jane Example-lake.jpg` for the original and `Jane Example-lake-high.jpg` for a smaller one, without what a file
     * system does not allow in a name. The original is found by its name, so a smaller one never takes it.
     */
    private fun PhotoDownload.fileName(): String {
        val suffix = if (quality == ImageQuality.Original) "" else "-${quality.name.lowercase()}"
        val name = listOf(author, photoId).filter { it.isNotBlank() }.joinToString("-")
        val safe = name.map { char -> if (char.isLetterOrDigit() || char in ALLOWED_IN_NAME) char else '_' }

        return safe.joinToString("").take(NAME_LENGTH) + suffix + ".jpg"
    }

    private companion object {
        const val PARALLEL_DOWNLOADS = 2
        const val HISTORY_SIZE = 100
        const val RESULTS_BUFFER = 16
        const val PERCENTS = 100
        const val UNKNOWN_WEIGHT_STEP = 256 * 1024L
        const val ALLOWED_IN_NAME = " -_"
        const val NAME_LENGTH = 100
    }
}