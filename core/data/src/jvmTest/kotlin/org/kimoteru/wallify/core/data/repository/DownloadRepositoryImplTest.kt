package org.kimoteru.wallify.core.data.repository

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.common.response.getOrNull
import org.kimoteru.wallify.core.data.TemporaryHome
import org.kimoteru.wallify.core.data.cache.FakeAppDispatchers
import org.kimoteru.wallify.core.data.download.DataStoreDownloadHistoryDataSource
import org.kimoteru.wallify.core.data.download.FileDownloader
import org.kimoteru.wallify.core.data.prefs.FakeDataStorePrefs
import org.kimoteru.wallify.core.domain.repository.DownloadResult
import org.kimoteru.wallify.core.model.download.DownloadStatus
import org.kimoteru.wallify.core.model.download.PhotoDownload
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.network.client.DownloadHttpClient
import org.kimoteru.wallify.core.platform.managers.files.CacheDirectoryProvider
import org.kimoteru.wallify.core.testing.data.photo
import org.kimoteru.wallify.core.testing.data.user
import org.kimoteru.wallify.core.testing.fake.FakePhotoFileStore

@OptIn(ExperimentalCoroutinesApi::class)
class DownloadRepositoryImplTest {

    private val home = TemporaryHome()
    private val dispatcher = UnconfinedTestDispatcher()
    private val dispatchers = FakeAppDispatchers(dispatcher)
    private val remote = FakePhotoRemoteDataSource().apply { download = Response.Success(URL) }
    private val preferences = FakeDataStorePrefs()
    private val files = FakePhotoFileStore(readSaved = { path -> File(path).readText() })

    /** The server answers with it; a test may hold it back. */
    private var gate: CompletableDeferred<Unit>? = null
    private var status = HttpStatusCode.OK
    private var running = 0
    private var mostRunning = 0

    @AfterTest
    fun restoreHome() = home.close()

    @Test
    fun photoIsReportedSavedForTheUserAndNotKeptTwice() = test { repository ->
        val result = async { repository.results.first() }

        repository.start(photo("lake", user = user(name = "Jane: Example")), ImageQuality.High)

        val saved = assertIs<DownloadResult.Saved>(result.await()).download
        assertEquals(listOf(ImageQuality.High), remote.trackedDownloads)
        assertEquals(mapOf("Jane_ Example-lake-high.jpg" to "picture"), files.saved)
        assertEquals(DownloadStatus.Done, saved.status)
        assertEquals("Jane_ Example-lake-high.jpg", saved.location)
        assertEquals(1f, saved.progress)
        assertTrue(home.files().isEmpty())
    }

    @Test
    fun startedPhotoIsNotTakenTwiceButItsOtherQualityIs() = test { repository ->
        gate = CompletableDeferred()

        repository.start(photo("lake"), ImageQuality.High)
        repository.start(photo("lake"), ImageQuality.High)
        repository.start(photo("lake"), ImageQuality.Original)

        assertEquals(listOf("lake-Original", "lake-High"), repository.downloads.value.map { it.id })
        gate?.complete(Unit)
    }

    @Test
    fun onlyTwoRunAtOnceAndTheRestWait() = test { repository ->
        val held = CompletableDeferred<Unit>().also { gate = it }
        listOf("a", "b", "c", "d").forEach { id -> repository.start(photo(id), ImageQuality.High) }

        repository.downloads.first { list -> list.count { it.status == DownloadStatus.Running } == 2 }
        assertEquals(2, repository.downloads.value.count { it.status == DownloadStatus.Waiting })

        held.complete(Unit)
        repository.downloads.first { list -> list.all { it.status == DownloadStatus.Done } }
        assertEquals(2, mostRunning)
    }

    @Test
    fun removedDownloadStopsAndLetsTheNextOneRun() = test { repository ->
        val held = CompletableDeferred<Unit>().also { gate = it }
        listOf("a", "b", "c").forEach { id -> repository.start(photo(id), ImageQuality.High) }
        repository.downloads.first { list -> list.count { it.status == DownloadStatus.Running } == 2 }

        repository.remove("a-High")

        repository.downloads.first { list -> list.count { it.status == DownloadStatus.Running } == 2 }
        assertEquals(listOf("c-High", "b-High"), repository.downloads.value.map { it.id })
        held.complete(Unit)
        repository.downloads.first { list -> list.all { it.status == DownloadStatus.Done } }
        assertEquals(2, files.saved.size)
    }

    @Test
    fun failedDownloadTellsWhyAndIsRepeated() = test { repository ->
        status = HttpStatusCode.NotFound
        val result = async { repository.results.first() }
        repository.start(photo("lake"), ImageQuality.High)
        assertEquals(404, assertIs<DownloadResult.Failed>(result.await()).error.code)
        assertEquals(DownloadStatus.Failed, repository.downloads.value.single().status)

        status = HttpStatusCode.OK
        repository.retry("lake-High")

        repository.downloads.first { list -> list.single().status == DownloadStatus.Done }
        assertEquals(1, files.saved.size)
    }

    @Test
    fun refusedReportDownloadsNothing() = test { repository ->
        remote.download = Response.Error(ResponseError(message = "limit", code = 403, isRateLimited = true))
        val result = async { repository.results.first() }

        repository.start(photo("lake"), ImageQuality.High)

        assertTrue(assertIs<DownloadResult.Failed>(result.await()).error.isRateLimited)
        assertEquals(0, mostRunning)
    }

    @Test
    fun listIsKeptAndWhatWasNotFinishedIsRepeatedAfterTheStart() = runTest(dispatcher) {
        val first = repository(backgroundScope)
        first.start(photo("lake"), ImageQuality.High)
        first.downloads.first { list -> list.single().status == DownloadStatus.Done }
        gate = CompletableDeferred()
        first.start(photo("sea"), ImageQuality.High)

        val second = repository(backgroundScope)
        second.downloads.first { it.size == 2 }

        assertEquals(
            listOf("sea-High" to DownloadStatus.Failed, "lake-High" to DownloadStatus.Done),
            second.downloads.value.map { it.id to it.status }
        )
    }

    @Test
    fun fileDeletedByTheUserIsOfferedAgain() = test { repository ->
        repository.start(photo("lake"), ImageQuality.High)
        repository.downloads.first { list -> list.single().status == DownloadStatus.Done }
        assertIs<Response.Success<Unit>>(repository.open("lake-High"))

        files.saved.clear()

        assertIs<Response.Error>(repository.open("lake-High"))
        assertEquals(DownloadStatus.Failed, repository.downloads.value.single().status)
        assertEquals(1, files.opened.size)
    }

    @Test
    fun endOfTheSessionStopsEverythingAndKeepsTheFiles() = test { repository ->
        repository.start(photo("lake"), ImageQuality.High)
        repository.downloads.first { list -> list.single().status == DownloadStatus.Done }
        gate = CompletableDeferred()
        repository.start(photo("sea"), ImageQuality.High)

        repository.clear()

        assertTrue(repository.downloads.value.isEmpty())
        assertEquals(1, files.saved.size)
        assertTrue(repository(backgroundScope).downloads.value.isEmpty())
    }

    @Test
    fun endedDownloadsLeaveTheListAndTheRunningStay() = test { repository ->
        repository.start(photo("lake"), ImageQuality.High)
        repository.downloads.first { list -> list.single().status == DownloadStatus.Done }
        gate = CompletableDeferred()
        repository.start(photo("sea"), ImageQuality.High)

        repository.removeEnded()

        assertEquals(listOf("sea-High"), repository.downloads.value.map { it.id })
        gate?.complete(Unit)
    }

    @Test
    fun progressIsUnknownWithoutTheWeight() {
        val download = PhotoDownload("a-High", "a", author = "", previewUrl = "", quality = ImageQuality.High)

        assertNull(download.progress)
        assertEquals(0.5f, download.copy(receivedBytes = 5, totalBytes = 10).progress)
    }

    @Test
    fun savedOriginalIsTakenWithoutADownloadEvenIfTheListHasForgottenIt() = test { repository ->
        repository.start(photo("lake"), ImageQuality.Original)
        repository.downloads.first { list -> list.all { it.status == DownloadStatus.Done } }
        val location = assertNotNull(repository.downloads.value.single().location)

        assertEquals(location, repository.getOriginal(photo("lake")) {}?.getOrNull())
        repository.removeEnded()
        assertEquals(location, repository.getOriginal(photo("lake")) {}?.getOrNull())

        assertEquals(1, remote.trackedDownloads.size)
        assertTrue(repository.downloads.value.isEmpty())
    }

    @Test
    fun missingOriginalIsDownloadedForTheUserInSilence() = test { repository ->
        val told = mutableListOf<DownloadResult>()
        backgroundScope.launch { repository.results.collect { told += it } }
        val progress = mutableListOf<Float>()
        // A smaller file of the same photo is not the original.
        repository.start(photo("lake"), ImageQuality.High)
        repository.downloads.first { list -> list.all { it.status == DownloadStatus.Done } }

        val location = assertIs<Response.Success<String>>(repository.getOriginal(photo("lake"), progress::add)).data

        assertEquals("picture", files.saved[location])
        assertEquals(listOf("lake-Original", "lake-High"), repository.downloads.value.map { it.id })
        assertEquals(1f, progress.last())
        assertEquals(listOf("lake-High"), told.map { it.download.id })
    }

    @Test
    fun deletedOriginalIsDownloadedAgain() = test { repository ->
        repository.getOriginal(photo("lake")) {}
        files.saved.clear()

        assertIs<Response.Success<String>>(repository.getOriginal(photo("lake")) {})

        assertEquals(2, remote.trackedDownloads.size)
    }

    @Test
    fun originalThatFailedOrWasTakenOffTheListIsNotWaitedForForever() = test { repository ->
        status = HttpStatusCode.InternalServerError
        assertIs<Response.Error>(repository.getOriginal(photo("lake")) {})

        gate = CompletableDeferred()
        val answer = async { repository.getOriginal(photo("sea")) {} }
        repository.downloads.first { list -> list.any { it.photoId == "sea" } }
        repository.remove("sea-Original")

        assertNull(answer.await())
    }

    private fun test(block: suspend TestScope.(DownloadRepositoryImpl) -> Unit) =
        runTest(dispatcher) { block(repository(backgroundScope)) }

    private fun repository(scope: CoroutineScope) = DownloadRepositoryImpl(
        photoRemoteDataSource = remote,
        fileDownloader = FileDownloader(
            client = DownloadHttpClient(
                HttpClient(MockEngine) {
                    engine {
                        dispatcher = this@DownloadRepositoryImplTest.dispatcher
                        addHandler {
                            running++
                            mostRunning = maxOf(mostRunning, running)
                            try {
                                gate?.await()
                            } finally {
                                running--
                            }
                            respond("picture", status, headersOf(HttpHeaders.ContentLength, "7"))
                        }
                    }
                }
            ),
            directoryProvider = CacheDirectoryProvider(),
            dispatchers = dispatchers
        ),
        fileStore = files,
        history = DataStoreDownloadHistoryDataSource(preferences, Json),
        dispatchers = dispatchers,
        scope = scope
    )

    private companion object {
        const val URL = "https://images.example.com/lake?fm=jpg"
    }
}