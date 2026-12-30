package org.kimoteru.wallify.core.data.repository

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.data.cache.BackendCache
import org.kimoteru.wallify.core.data.cache.CacheTtl
import org.kimoteru.wallify.core.data.prefs.FakeDataStorePrefs
import org.kimoteru.wallify.core.data.remote.UserRemoteDataSource
import org.kimoteru.wallify.core.data.session.AccountChanges
import org.kimoteru.wallify.core.data.session.SavedCurrentUser
import org.kimoteru.wallify.core.data.session.SessionSignals
import org.kimoteru.wallify.core.data.session.SignedInUser
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.UserPhotosOrder
import org.kimoteru.wallify.core.model.stats.Statistics
import org.kimoteru.wallify.core.model.user.UpdateUserParams
import org.kimoteru.wallify.core.model.user.User
import org.kimoteru.wallify.core.network.headers.HeadersCollectorRepositoryImpl
import org.kimoteru.wallify.core.testing.data.SampleData
import org.kimoteru.wallify.core.testing.data.collection
import org.kimoteru.wallify.core.testing.data.photo
import org.kimoteru.wallify.core.testing.data.user
import org.kimoteru.wallify.core.testing.fake.FakeAppDispatchers
import org.kimoteru.wallify.core.testing.fake.FakeConnectivityRepository
import org.kimoteru.wallify.core.testing.fake.FakeSessionRepository

@OptIn(ExperimentalCoroutinesApi::class)
class UserRepositoryImplTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val cache = CacheTestEnvironment(dispatcher)
    private val preferences = FakeDataStorePrefs()
    private val headers = HeadersCollectorRepositoryImpl()
    private val session = FakeSessionRepository()
    private val remote = FakeUserRemoteDataSource()

    @AfterTest
    fun closeDatabase() = cache.database.close()

    @Test
    fun collectionsOfAUserAreLoadedAndReadFromTheDatabase() = runTest(dispatcher) {
        remote.collections = Response.Success(listOf(collection(id = "1"), collection(id = "2")))

        val shown = repository().getUserCollectionsFlow("jane").shownItems()

        assertEquals(listOf("1", "2"), shown.map { it.id })
    }

    @Test
    fun signedInUserIsLoadedAndSaved() = runTest(dispatcher) {
        val repository = repository()

        signIn("one")

        assertEquals("jane", repository.currentUser.value?.username)
        assertEquals("jane", cache.database.userDao().getCurrent()?.username)
    }

    @Test
    fun startWithTheSameSessionShowsTheSavedUserWithoutARequest() = runTest(dispatcher) {
        repository()
        signIn("one")
        headers.updateAuthorization(null)

        val restarted = repository()
        signIn("one")

        assertEquals("jane", restarted.currentUser.value?.username)
        assertEquals(1, remote.currentUserRequests)
    }

    @Test
    fun anotherAccountReplacesTheUser() = runTest(dispatcher) {
        val repository = repository()
        signIn("one")
        remote.currentUser = Response.Success(user(id = "u2", username = "kim"))

        signIn("two")

        assertEquals("kim", repository.currentUser.value?.username)
        assertEquals("kim", cache.database.userDao().getCurrent()?.username)
    }

    @Test
    fun signOutForgetsTheUser() = runTest(dispatcher) {
        val repository = repository()
        signIn("one")

        session.clear()
        headers.updateAuthorization(null)
        runCurrent()

        assertNull(repository.currentUser.value)
    }

    @Test
    fun changedProfileReachesTheCurrentUser() = runTest(dispatcher) {
        val repository = repository()
        signIn("one")
        remote.updated = Response.Success(user(username = "jane", location = "Bergen"))

        repository.updateCurrentUser(UpdateUserParams(location = "Bergen"))
        runCurrent()

        assertEquals("Bergen", repository.currentUser.value?.location)
    }

    @Test
    fun rejectedChangeLeavesTheUserAsItWas() = runTest(dispatcher) {
        val repository = repository()
        signIn("one")
        remote.updated = Response.Error(ResponseError(message = "taken", code = 422))

        assertIs<Response.Error>(repository.updateCurrentUser(UpdateUserParams(username = "kim")))
        runCurrent()

        assertEquals("jane", repository.currentUser.value?.username)
    }

    /** The user has changed the name on the website and opens the own profile from a photo, which has the new one. */
    @Test
    fun ownProfileUnderANewNameKeepsTheUserSignedIn() = runTest(dispatcher) {
        val repository = repository()
        signIn("one")
        remote.user = Response.Success(user(username = "jane.new"))

        shownUser(repository, "jane.new")
        runCurrent()

        assertEquals("jane.new", repository.currentUser.value?.username)
    }

    @Test
    fun emailOfTheOwnProfileSurvivesItsPublicCopy() = runTest(dispatcher) {
        remote.currentUser = Response.Success(SampleData.currentUser)
        val repository = repository()
        signIn("one")
        cache.time.now += CacheTtl.Item.inWholeMilliseconds
        remote.user = Response.Success(SampleData.currentUser.copy(email = null, bio = "New"))

        repository.getUserFlow("jane").filterIsInstance<Resource.Success<User>>().first { it.data.bio == "New" }
        runCurrent()

        assertEquals(SampleData.currentUser.email, repository.currentUser.value?.email)
    }

    @Test
    fun uploadedPhotosMakeTheListAndTheProfileStale() = runTest(dispatcher) {
        remote.user = Response.Success(user())
        remote.photos = Response.Success(listOf(photo("a")))
        val repository = repository()
        shownUser(repository, "jane")
        assertEquals(listOf("a"), repository.getUserPhotosFlow("jane").shownItems().map { it.id })
        repository.getUserPhotosFlow("jane").shownItems()
        assertEquals(1, remote.userRequests)
        assertEquals(1, remote.photoRequests)

        repository.invalidateUserPhotos("jane")
        shownUser(repository, "jane")
        repository.getUserPhotosFlow("jane").shownItems()
        runCurrent()

        assertEquals(2, remote.userRequests)
        assertEquals(2, remote.photoRequests)
    }

    @Test
    fun collectionsAndStatisticsAreSavedForTheNextTime() = runTest(dispatcher) {
        remote.collections = Response.Success(listOf(collection(id = "7"), collection(id = "8")))
        remote.statistics = Response.Success(SampleData.statistics)
        val repository = repository()

        val collections = repository.getUserCollectionListFlow("jane").success()
        val statistics = repository.getUserStatisticsFlow("jane").success()
        remote.collections = Response.Error(OFFLINE)
        remote.statistics = Response.Error(OFFLINE)

        assertEquals(listOf("7", "8"), collections.map { it.id })
        assertEquals(collections, repository.getUserCollectionListFlow("jane").success())
        assertEquals(SampleData.statistics, statistics)
        assertEquals(statistics, repository.getUserStatisticsFlow("jane").success())
    }

    private suspend fun TestScope.signIn(token: String) {
        session.updateAuthToken(token)
        headers.updateAuthorization("Bearer $token")
        runCurrent()
    }

    private suspend fun shownUser(repository: UserRepositoryImpl, username: String): User =
        repository.getUserFlow(username).success()

    private suspend fun <T> Flow<Resource<T>>.success(): T =
        filterIsInstance<Resource.Success<T>>().first().data

    private fun TestScope.repository(): UserRepositoryImpl {
        val backend = cache.backend(FakeAppDispatchers(dispatcher))

        return UserRepositoryImpl(
            signedInUser = signedInUser(backend),
            profiles = UserProfiles(remote, cache.database.userDao(), cache.database.statsDao(), backend),
            lists = UserLists(remote, cache.database.photoDao(), cache.database.collectionDao(), backend)
        )
    }

    private fun TestScope.signedInUser(backend: BackendCache) = SignedInUser(
        userRemoteDataSource = remote,
        saved = SavedCurrentUser(cache.database.userDao(), preferences, backend),
        cache = backend,
        changes = AccountChanges(backgroundScope),
        scope = backgroundScope,
        signals = SessionSignals(headers, session, FakeConnectivityRepository())
    )

    private companion object {
        val OFFLINE = ResponseError(message = "offline", code = ResponseError.DEBUG_ERROR_CODE)
    }
}

private class FakeUserRemoteDataSource : UserRemoteDataSource {
    var currentUser: Response<User> = Response.Success(user())
    var updated: Response<User> = notSet()
    var user: Response<User> = notSet()
    var photos: Response<List<Photo>> = notSet()
    var collections: Response<List<PhotoCollection>> = notSet()
    var statistics: Response<Statistics> = notSet()
    var currentUserRequests = 0
    var userRequests = 0
    var photoRequests = 0

    override val uploadPageUrl: String = "https://example.com/upload"

    override suspend fun getCurrentUser(): Response<User> {
        currentUserRequests++
        return currentUser
    }

    override suspend fun updateCurrentUser(params: UpdateUserParams): Response<User> = updated

    override suspend fun getUser(username: String): Response<User> {
        userRequests++
        return user
    }

    override suspend fun getUserPhotos(
        username: String,
        page: Int,
        size: Int,
        order: UserPhotosOrder?,
        orientation: PhotoOrientation?
    ): Response<List<Photo>> {
        photoRequests++
        return photos
    }

    override suspend fun getUserCollections(username: String, page: Int, size: Int): Response<List<PhotoCollection>> =
        collections

    override suspend fun getUserStatistics(username: String, quantity: Int?): Response<Statistics> = statistics

    private fun notSet() = Response.Error(ResponseError(message = "The test has set no answer"))
}