package org.kimoteru.wallify.core.data.repository

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.headersOf
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.common.response.getOrNull
import org.kimoteru.wallify.core.data.TemporaryHome
import org.kimoteru.wallify.core.data.cache.CacheTtl
import org.kimoteru.wallify.core.data.cache.FakeAppDispatchers
import org.kimoteru.wallify.core.data.download.FileDownloader
import org.kimoteru.wallify.core.data.remote.PhotoRemoteDataSource
import org.kimoteru.wallify.core.data.session.AccountChanges
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoCoordinates
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.RandomPhotoQuery
import org.kimoteru.wallify.core.model.photo.UpdatePhotoParams
import org.kimoteru.wallify.core.network.client.DownloadHttpClient
import org.kimoteru.wallify.core.storage.CacheDirectoryProvider
import org.kimoteru.wallify.core.testing.data.photo

class PhotoRepositoryImplTest {

    private val cache = CacheTestEnvironment()
    private val home = TemporaryHome()
    private val fileRequests = mutableListOf<HttpMethod>()
    private val remote = FakePhotoRemoteDataSource()
    private val repository = PhotoRepositoryImpl(
        photoRemoteDataSource = remote,
        photoDao = cache.database.photoDao(),
        cacheLoader = cache.loader,
        cacheStore = cache.store,
        fileDownloader = FileDownloader(
            client = DownloadHttpClient(
                HttpClient(
                    MockEngine { request ->
                        fileRequests += request.method
                        respond(content = "picture", headers = headersOf(HttpHeaders.ContentLength, "7"))
                    }
                )
            ),
            directoryProvider = CacheDirectoryProvider(),
            dispatchers = FakeAppDispatchers()
        ),
        dispatchers = FakeAppDispatchers(),
        changes = AccountChanges(CoroutineScope(SupervisorJob()))
    )

    @AfterTest
    fun closeDatabase() {
        cache.database.close()
        home.close()
    }

    @Test
    fun feedIsLoadedAndReadFromTheDatabase() = runTest {
        remote.photos = Response.Success(listOf(photo("lake"), photo("sea")))

        assertEquals(listOf("lake", "sea"), repository.getPhotosFlow().shownItems().map { it.id })
    }

    @Test
    fun downloadIsReportedInTheChosenQuality() = runTest {
        remote.download = Response.Success("https://images.example.com/lake")

        val url = repository.trackDownload(photoId = "lake", quality = ImageQuality.High)

        assertEquals("https://images.example.com/lake", url.getOrNull())
        assertEquals(listOf(ImageQuality.High), remote.trackedDownloads)
    }

    @Test
    fun weightOfTheOriginalIsToldWithoutADownload() = runTest {
        assertEquals(7L, repository.getOriginalSize(photo("lake")).getOrNull())

        assertEquals(listOf(HttpMethod.Head), fileRequests)
    }

    @Test
    fun summaryKeepsThePlaceAndTheLicenseOfTheWholePhoto() = runTest {
        val whole = photo(
            id = "a",
            location = "Oslo",
            coordinates = PhotoCoordinates(latitude = 59.9, longitude = 10.7),
            isPublicDomain = true
        )
        remote.photo = Response.Success(whole)
        shownPhoto("a")

        cache.store.savePhotoSummaries(listOf(photo("a", description = "New")))

        val shown = shownPhoto("a")
        assertEquals("New", shown.description)
        assertEquals(whole.location, shown.location)
        assertEquals(whole.coordinates, shown.coordinates)
        assertEquals(whole.isPublicDomain, shown.isPublicDomain)
    }

    @Test
    fun randomPhotoIsSavedForItsScreen() = runTest {
        remote.photo = Response.Success(photo("random"))

        assertEquals("random", assertIs<Response.Success<Photo>>(repository.getRandomPhoto(RandomPhotoQuery())).data.id)
        assertEquals("random", shownPhoto("random").id)
    }

    @Test
    fun savedRandomSetIsShownWithoutARequest() = runTest {
        remote.random = Response.Success(listOf(photo("a"), photo("b")))
        repository.getRandomPhotos(count = 2)

        val saved = repository.getRandomPhotos(count = 2, forceRefresh = false)

        assertEquals(listOf("a", "b"), saved.getOrNull()?.map { it.id })
        assertEquals(1, remote.randomRequests)
    }

    @Test
    fun oldRandomSetIsAskedForAgain() = runTest {
        remote.random = Response.Success(listOf(photo("a")))
        repository.getRandomPhotos(count = 1)
        cache.time.now += CacheTtl.Feed.inWholeMilliseconds

        repository.getRandomPhotos(count = 1, forceRefresh = false)

        assertEquals(2, remote.randomRequests)
    }

    @Test
    fun setsOfDifferentFiltersAreKeptApart() = runTest {
        remote.random = Response.Success(listOf(photo("a")))
        repository.getRandomPhotos(count = 1)
        remote.random = Response.Success(listOf(photo("b")))

        val portraits = repository.getRandomPhotos(
            count = 1,
            query = RandomPhotoQuery(orientation = PhotoOrientation.Portrait),
            forceRefresh = false
        )

        assertEquals(listOf("b"), portraits.getOrNull()?.map { it.id })
    }

    @Test
    fun savedSetStandsInWhenTheBackendIsDown() = runTest {
        remote.random = Response.Success(listOf(photo("a")))
        repository.getRandomPhotos(count = 1)
        remote.random = Response.Error(SERVER_ERROR)

        assertEquals(listOf("a"), repository.getRandomPhotos(count = 1).getOrNull()?.map { it.id })
    }

    @Test
    fun failureWithoutASavedSetIsReported() = runTest {
        remote.random = Response.Error(SERVER_ERROR)

        assertIs<Response.Error>(repository.getRandomPhotos(count = 1))
    }

    @Test
    fun openedPhotosAreAskedForWhateverTheBackgroundHasSpent() = runTest {
        repeat(5) { cache.budget.tryTake() }
        remote.photo = Response.Success(photo("a", description = "Whole"))

        assertEquals("Whole", shownPhoto("a").description)
    }

    @Test
    fun changedPhotoReachesItsScreen() = runTest {
        remote.photo = Response.Success(photo("a", description = "Old"))
        assertEquals("Old", shownPhoto("a").description)
        remote.updated = Response.Success(photo("a", description = "New"))

        repository.updatePhoto("a", UpdatePhotoParams(description = "New"))

        assertEquals("New", shownPhoto("a").description)
        assertEquals(1, remote.photoRequests)
    }

    @Test
    fun rejectedChangeLeavesThePhotoAsItWas() = runTest {
        remote.photo = Response.Success(photo("a", description = "Old"))
        shownPhoto("a")
        remote.updated = Response.Error(ResponseError(message = "forbidden", code = 403))

        assertIs<Response.Error>(repository.updatePhoto("a", UpdatePhotoParams(description = "New")))

        assertEquals("Old", shownPhoto("a").description)
    }

    private suspend fun shownPhoto(id: String): Photo =
        repository.getPhotoFlow(id).filterIsInstance<Resource.Success<Photo>>().first().data

    private companion object {
        val SERVER_ERROR = ResponseError(message = "down", code = 500)
    }
}

internal class FakePhotoRemoteDataSource : PhotoRemoteDataSource {
    var photo: Response<Photo> = notSet()
    var photos: Response<List<Photo>> = notSet()
    var updated: Response<Photo> = notSet()
    var random: Response<List<Photo>> = notSet()
    var download: Response<String> = notSet()
    val trackedDownloads = mutableListOf<ImageQuality>()
    var photoRequests = 0
    var randomRequests = 0

    override suspend fun getPhotos(page: Int, size: Int): Response<List<Photo>> = photos

    override suspend fun getPhoto(id: String): Response<Photo> {
        photoRequests++
        return photo
    }

    override suspend fun getRandomPhoto(query: RandomPhotoQuery): Response<Photo> = photo

    override suspend fun getRandomPhotos(count: Int, query: RandomPhotoQuery): Response<List<Photo>> {
        randomRequests++
        return random
    }

    override suspend fun trackDownload(id: String, quality: ImageQuality): Response<String> {
        trackedDownloads += quality
        return download
    }

    override suspend fun updatePhoto(id: String, params: UpdatePhotoParams): Response<Photo> = updated

    private fun notSet() = Response.Error(ResponseError(message = "The test has set no answer"))
}