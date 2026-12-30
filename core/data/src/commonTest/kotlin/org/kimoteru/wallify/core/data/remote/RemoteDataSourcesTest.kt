package org.kimoteru.wallify.core.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.getOrNull
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.RandomPhotoQuery
import org.kimoteru.wallify.core.model.photo.SearchPhotosQuery
import org.kimoteru.wallify.core.model.photo.UpdatePhotoParams
import org.kimoteru.wallify.core.model.user.UpdateUserParams
import org.kimoteru.wallify.core.network.api.AuthApi
import org.kimoteru.wallify.core.network.api.CollectionsApi
import org.kimoteru.wallify.core.network.api.PhotosApi
import org.kimoteru.wallify.core.network.api.SearchApi
import org.kimoteru.wallify.core.network.api.TopicsApi
import org.kimoteru.wallify.core.network.api.UsersApi
import org.kimoteru.wallify.core.network.api.WebLinks
import org.kimoteru.wallify.core.network.client.HttpClientFactory
import org.kimoteru.wallify.core.network.config.ApiCredentials
import org.kimoteru.wallify.core.network.config.StaticNetworkConfig
import org.kimoteru.wallify.core.network.headers.HeadersCollectorRepositoryImpl
import org.kimoteru.wallify.core.network.session.SessionExpiryCollectorImpl
import org.kimoteru.wallify.core.network.stats.RequestStatsCollectorImpl

/** What the backend answers reaches the app as its own models, the same for every source. */
class RemoteDataSourcesTest {

    /** The answer of the backend to the next requests. */
    private var answer = ""
    private var status = HttpStatusCode.OK

    private val client: HttpClient = HttpClientFactory(
        networkConfig = StaticNetworkConfig(baseUrl = "https://api.example.com/"),
        headersCollector = HeadersCollectorRepositoryImpl(),
        requestStatsCollector = RequestStatsCollectorImpl(),
        sessionExpiryCollector = SessionExpiryCollectorImpl()
    ).create(
        engine = MockEngine {
            respond(
                content = answer,
                status = status,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            )
        }
    )

    private val photos = PhotoRemoteDataSourceImpl(PhotosApi(client))
    private val collections = CollectionRemoteDataSourceImpl(CollectionsApi(client))
    private val topics = TopicRemoteDataSourceImpl(TopicsApi(client))
    private val search = SearchRemoteDataSourceImpl(SearchApi(client))
    private val users = UserRemoteDataSourceImpl(UsersApi(client), WebLinks())
    private val auth = AuthRemoteDataSourceImpl(
        AuthApi(client, ApiCredentials(accessKey = "access", secretKey = "secret"))
    )

    @AfterTest
    fun closeClient() = client.close()

    @Test
    fun photosAreRead() = runTest {
        answer = "[$PHOTO]"
        assertEquals(listOf("p1"), photos.getPhotos(page = 1, size = 30).getOrNull()?.map { it.id })
        assertEquals(1, photos.getRandomPhotos(count = 1, query = RandomPhotoQuery()).getOrNull()?.size)

        answer = PHOTO
        assertEquals("lake", photos.getPhoto("p1").getOrNull()?.description)
        assertEquals("jane", photos.getRandomPhoto(RandomPhotoQuery()).getOrNull()?.user?.username)
        assertEquals("p1", photos.updatePhoto("p1", UpdatePhotoParams(description = "lake")).getOrNull()?.id)
    }

    @Test
    fun downloadGivesTheAddressOfTheFile() = runTest {
        answer = """{"url": "https://images.example.com/p1?ixid=1"}"""

        val url = photos.trackDownload("p1", ImageQuality.Original).getOrNull().orEmpty()

        assertTrue(url.startsWith("https://images.example.com/p1?ixid=1"), url)
        assertTrue("dl=p1.jpg" in url, url)
    }

    @Test
    fun collectionsAreReadAndChanged() = runTest {
        answer = "[$COLLECTION]"
        assertEquals(listOf("c1"), collections.getCollections(page = 1, size = 30).getOrNull()?.map { it.id })
        assertEquals(listOf("Sea"), collections.getRelatedCollections("c1").getOrNull()?.map { it.title })

        answer = "[$PHOTO]"
        assertEquals(
            listOf("p1"),
            collections.getCollectionPhotos("c1", page = 1, size = 30, orientation = null, order = null)
                .getOrNull()?.map { it.id }
        )

        answer = COLLECTION
        assertEquals("Sea", collections.getCollection("c1").getOrNull()?.title)
        assertEquals("c1", collections.createCollection("Sea", description = null, isPrivate = true).getOrNull()?.id)
        assertEquals(
            "c1",
            collections.updateCollection("c1", title = "Sea", description = null, isPrivate = null).getOrNull()?.id
        )

        status = HttpStatusCode.NoContent
        answer = ""
        assertEquals(Response.Success(Unit), collections.deleteCollection("c1"))
    }

    @Test
    fun photoGoesIntoACollectionAndOut() = runTest {
        answer = """{"photo": $PHOTO, "collection": $COLLECTION}"""

        val added = collections.addPhotoToCollection(collectionId = "c1", photoId = "p1").getOrNull()
        val removed = collections.removePhotoFromCollection(collectionId = "c1", photoId = "p1").getOrNull()

        assertEquals("p1" to "c1", added?.run { photo?.id to collection.id })
        assertEquals(added, removed)
    }

    @Test
    fun topicsAreRead() = runTest {
        answer = "[$TOPIC]"
        assertEquals(
            listOf("nature"),
            topics.getTopics(ids = emptyList(), order = null, page = 1, size = 10).getOrNull()?.map { it.slug }
        )

        answer = TOPIC
        assertEquals("Nature", topics.getTopic("nature").getOrNull()?.title)

        answer = "[$PHOTO]"
        assertEquals(
            1,
            topics.getTopicPhotos("nature", orientation = null, order = null, page = 1, size = 30).getOrNull()?.size
        )
    }

    @Test
    fun everyKindOfSearchGivesItsResults() = runTest {
        answer = """{"total": 1, "total_pages": 1, "results": [$PHOTO]}"""
        val found = search.searchPhotos(SearchPhotosQuery(query = "lake"), languageTag = "ru", page = 1, size = 30)
        assertEquals(listOf("p1"), found.getOrNull()?.map { it.id })

        answer = """{"total": 1, "total_pages": 1, "results": [$COLLECTION]}"""
        assertEquals(listOf("c1"), search.searchCollections("sea", page = 1, size = 30).getOrNull()?.map { it.id })

        answer = """{"total": 1, "total_pages": 1, "results": [$USER]}"""
        assertEquals(listOf("jane"), search.searchUsers("jane", page = 1, size = 30).getOrNull()?.map { it.username })
    }

    @Test
    fun userAndEverythingOfTheUserAreRead() = runTest {
        answer = USER
        assertEquals("jane", users.getCurrentUser().getOrNull()?.username)
        assertEquals("jane", users.getUser("jane").getOrNull()?.username)
        assertEquals("jane", users.updateCurrentUser(UpdateUserParams(location = "Oslo")).getOrNull()?.username)

        answer = "[$PHOTO]"
        assertEquals(
            1,
            users.getUserPhotos("jane", page = 1, size = 30, order = null, orientation = null).getOrNull()?.size
        )

        answer = "[$COLLECTION]"
        assertEquals(1, users.getUserCollections("jane", page = 1, size = 30).getOrNull()?.size)

        answer = """{
            "username": "jane",
            "downloads": {"total": 7, "historical": {"change": 1, "values": [{"date": "2026-12-26", "value": 3}]}},
            "views": {"total": 9}
        }"""
        val statistics = users.getUserStatistics("jane", quantity = 30).getOrNull()
        assertEquals(7L to 9L, statistics?.run { downloads?.total?.toLong() to views?.total?.toLong() })
        assertTrue(users.uploadPageUrl.isNotBlank())
    }

    @Test
    fun signInExchangesTheCodeForAToken() = runTest {
        answer = """{"access_token": "token", "token_type": "bearer", "scope": "public", "created_at": 1}"""

        assertEquals(Response.Success("token"), auth.requestToken(code = "code", redirectUri = REDIRECT))
        assertTrue("access" in auth.getAuthorizationUrl(REDIRECT, state = "state-1"))
        assertNull(auth.parseRedirect(url = "https://example.com", redirectUri = REDIRECT, state = "state-1"))
    }

    @Test
    fun failureOfTheBackendIsPassedOn() = runTest {
        status = HttpStatusCode.NotFound
        answer = """{"errors": ["Couldn't find Photo"]}"""

        val error = assertIs<Response.Error>(photos.getPhoto("p1")).errorData

        assertEquals(404 to "Couldn't find Photo", error.code to error.message)
    }

    private companion object {
        const val REDIRECT = "wallify://oauth/callback"
        const val USER = """{"id": "u1", "username": "jane", "name": "Jane Example"}"""
        const val PHOTO = """{
            "id": "p1", "width": 30, "height": 20, "description": "lake", "user": $USER,
            "urls": {"raw": "https://images.example.com/p1", "regular": "https://images.example.com/p1?w=1080"}
        }"""
        const val COLLECTION = """{"id": "c1", "title": "Sea", "total_photos": 1, "user": $USER}"""
        const val TOPIC = """{"id": "t1", "slug": "nature", "title": "Nature", "owners": []}"""
    }
}