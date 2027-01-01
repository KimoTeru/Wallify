package org.kimoteru.wallify.core.data.download

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.IOException
import okio.Path
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.data.TemporaryHome
import org.kimoteru.wallify.core.data.cache.FakeAppDispatchers
import org.kimoteru.wallify.core.network.client.DownloadHttpClient
import org.kimoteru.wallify.core.platform.managers.files.JvmCacheDirectoryProvider

class FileDownloaderTest {

    private val home = TemporaryHome()
    private var status = HttpStatusCode.OK
    private var content = "picture"
    private var failure: Exception? = null
    private var requests = 0
    private val downloader = FileDownloader(
        client = DownloadHttpClient(
            HttpClient(
                MockEngine {
                    requests++
                    failure?.let { throw it }
                    respond(content = content, status = status)
                }
            )
        ),
        directoryProvider = JvmCacheDirectoryProvider(),
        dispatchers = FakeAppDispatchers()
    )

    @AfterTest
    fun restoreHome() = home.close()

    @Test
    fun downloadedFileIsReused() = runTest {
        val first = assertIs<Response.Success<Path>>(downloader.getOrDownload(URL, name = "lake")).data
        val second = assertIs<Response.Success<Path>>(downloader.getOrDownload(URL, name = "lake")).data

        assertEquals("picture", FileSystem.SYSTEM.read(first) { readUtf8() })
        assertEquals(first, second)
        assertEquals(1, requests)
    }

    @Test
    fun callsAtOnceShareOneDownload() = runTest {
        List(3) { async { downloader.getOrDownload(URL, name = "lake") } }.awaitAll()

        assertEquals(1, requests)
    }

    @Test
    fun nameCannotLeaveTheFolder() = runTest {
        val file = assertIs<Response.Success<Path>>(downloader.getOrDownload(URL, name = "../../lake")).data

        assertEquals("______lake.jpg", file.name)
    }

    @Test
    fun refusedDownloadKeepsItsStatusAndLeavesNoFile() = runTest {
        status = HttpStatusCode.NotFound

        val answer = downloader.getOrDownload(URL, name = "lake")

        assertEquals(404, assertIs<Response.Error>(answer).errorData.code)
        assertTrue(home.files().isEmpty())
    }

    @Test
    fun emptyFileIsAnError() = runTest {
        content = ""

        assertIs<Response.Error>(downloader.getOrDownload(URL, name = "lake"))

        assertTrue(home.files().isEmpty())
    }

    @Test
    fun brokenConnectionIsAnErrorAndTheNextCallTriesAgain() = runTest {
        failure = IOException("offline")
        assertIs<Response.Error>(downloader.getOrDownload(URL, name = "lake"))
        failure = null

        assertIs<Response.Success<Path>>(downloader.getOrDownload(URL, name = "lake"))
    }

    @Test
    fun missingAddressIsAnErrorWithoutARequest() = runTest {
        assertIs<Response.Error>(downloader.getOrDownload(url = " ", name = "lake"))

        assertEquals(0, requests)
    }

    @Test
    fun clearedFilesAreGone() = runTest {
        downloader.getOrDownload(URL, name = "lake")
        downloader.getOrDownload(URL, name = "sea")

        downloader.clear()

        assertTrue(home.files().isEmpty())
    }

    private companion object {
        const val URL = "https://images.example.com/lake.jpg"
    }
}