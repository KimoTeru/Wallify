package org.kimoteru.wallify.core.data.download

import io.ktor.client.request.head
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.contentLength
import io.ktor.http.isSuccess
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path
import okio.buffer
import okio.use
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.extensions.Empty
import org.kimoteru.wallify.core.common.extensions.formatFromUrl
import org.kimoteru.wallify.core.common.extensions.nullIfBlank
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.common.response.responseOf
import org.kimoteru.wallify.core.network.client.DownloadHttpClient
import org.kimoteru.wallify.core.platform.managers.files.CacheDirectoryProvider
import org.koin.core.annotation.Singleton

/**
 * Downloads files by URL into the app cache and reuses them on the next call.
 *
 * Concurrent calls for the same file wait for the first download instead of starting another one.
 * The file is written to a temporary path and moved into place, so a failed download never leaves a broken file.
 * It uses the plain download client: no base URL and no API or session headers are sent.
 */
@Singleton
class FileDownloader(
    private val client: DownloadHttpClient,
    private val directoryProvider: CacheDirectoryProvider,
    private val dispatchers: AppDispatchers,
    private val fileSystem: FileSystem = FileSystem.SYSTEM
) {
    /** Guards [locks]. */
    private val locksGuard = Mutex()

    /** A lock per file, so one file is not downloaded twice at once. */
    private val locks = mutableMapOf<String, Mutex>()

    /**
     * Returns the cached file for [url] or downloads it. [name] is the file name without extension. [onProgress] gets
     * the received bytes and the weight of the file, `null` if the server does not tell it.
     */
    suspend fun getOrDownload(
        url: String?,
        name: String,
        onProgress: (received: Long, total: Long?) -> Unit = { _, _ -> }
    ): Response<Path> = withContext(dispatchers.io) {
        val safeUrl = url?.nullIfBlank()
            ?: return@withContext Response.Error(ResponseError("Empty URL"))

        val target = directory() / "${name.toSafeFileName()}.${safeUrl.formatFromUrl()}"

        lockFor(target.name).withLock {
            if (isUsable(target)) {
                Response.Success(target)
            } else {
                download(safeUrl, target, onProgress)
            }
        }
    }

    /** How many bytes the file at [url] has; only the headers are asked for, nothing is downloaded. */
    suspend fun sizeOf(url: String): Response<Long> = withContext(dispatchers.io) {
        responseOf {
            val response = client.client.head(url)
            check(response.status.isSuccess()) { "The size was not told: ${response.status}" }
            checkNotNull(response.contentLength()) { "The server does not tell the size" }
        }
    }

    /** Removes the cached file of [url], if there is one. */
    suspend fun delete(name: String, url: String): Response<Unit> = withContext(dispatchers.io) {
        responseOf {
            val target = directory() / "${name.toSafeFileName()}.${url.formatFromUrl()}"
            if (fileSystem.exists(target)) fileSystem.delete(target)
        }
    }

    /** Deletes every downloaded file. */
    suspend fun clear(): Response<Unit> = withContext(dispatchers.io) {
        locksGuard.withLock {
            responseOf {
                val folder = directory()
                if (fileSystem.exists(folder)) fileSystem.deleteRecursively(folder)
            }
        }
    }

    /** The file goes to the disk in parts: a photo of tens of megabytes is never whole in memory. */
    private suspend fun download(
        url: String,
        target: Path,
        onProgress: (received: Long, total: Long?) -> Unit
    ): Response<Path> {
        val temp = directory() / "${target.name}.tmp"

        return try {
            client.client.prepareGet(url).execute { response ->
                if (!response.status.isSuccess()) {
                    return@execute Response.Error(ResponseError(response.status.description, response.status.value))
                }

                fileSystem.createDirectories(directory())
                val received = save(response.bodyAsChannel(), temp) { onProgress(it, response.contentLength()) }
                check(received > 0L) { "Downloaded file is empty" }

                fileSystem.atomicMove(temp, target)
                Response.Success(target)
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (exception: Exception) {
            Response.Error(ResponseError(exception.message ?: "Download error"))
        } finally {
            fileSystem.delete(temp, mustExist = false)
        }
    }

    /** Writes [channel] into [file] and returns the number of bytes. */
    private suspend fun save(channel: ByteReadChannel, file: Path, onReceived: (Long) -> Unit): Long {
        val buffer = ByteArray(BUFFER_SIZE)
        var received = 0L

        fileSystem.sink(file).buffer().use { sink ->
            while (true) {
                val count = channel.readAvailable(buffer)
                if (count < 0) break

                sink.write(buffer, 0, count)
                received += count
                onReceived(received)
            }
        }

        return received
    }

    /** Whether the file is there and not empty. */
    private fun isUsable(path: Path): Boolean =
        fileSystem.exists(path) && (fileSystem.metadataOrNull(path)?.size ?: 0L) > 0L

    /** The folder of the cached files. */
    private fun directory(): Path = directoryProvider.directory() / DOWNLOADS_DIRECTORY

    /** The lock of one file, made on the first request. */
    private suspend fun lockFor(key: String): Mutex = locksGuard.withLock {
        locks.getOrPut(key) { Mutex() }
    }

    /** Only what every file system allows in a name; never empty. */
    private fun String.toSafeFileName(): String =
        map { char -> if (char.isLetterOrDigit() || char == '-' || char == '_') char else '_' }
            .joinToString(String.Empty)
            .ifEmpty { "file" }

    /** Where the files being received lie and how much is read at a time. */
    private companion object {
        /** Folder of the app for the files, inside the directory of the platform. */
        const val DOWNLOADS_DIRECTORY = "downloads"

        /** Bytes read from the network in one step; the progress is reported after each. */
        const val BUFFER_SIZE = 64 * 1024
    }
}