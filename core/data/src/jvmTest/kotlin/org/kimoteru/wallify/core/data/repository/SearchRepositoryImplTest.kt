package org.kimoteru.wallify.core.data.repository

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.data.remote.SearchRemoteDataSource
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoColor
import org.kimoteru.wallify.core.model.photo.SearchPhotosQuery
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.model.user.User
import org.kimoteru.wallify.core.testing.data.SampleData
import org.kimoteru.wallify.core.testing.data.collection
import org.kimoteru.wallify.core.testing.data.photo
import org.kimoteru.wallify.core.testing.data.user
import org.kimoteru.wallify.core.testing.fake.FakeAppDispatchers
import org.kimoteru.wallify.core.testing.fake.FakeUserSettingsRepository

@OptIn(ExperimentalCoroutinesApi::class)
class SearchRepositoryImplTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val cache = CacheTestEnvironment(dispatcher)
    private val settings = FakeUserSettingsRepository(UserSettings(languageTag = "ru"))
    private val remote = FakeSearchRemoteDataSource()
    private val repository = SearchRepositoryImpl(
        searchRemoteDataSource = remote,
        photoDao = cache.database.photoDao(),
        collectionDao = cache.database.collectionDao(),
        userDao = cache.database.userDao(),
        userSettingsRepository = settings,
        cacheLoader = cache.loader,
        cacheStore = cache.store,
        dispatchers = FakeAppDispatchers(dispatcher)
    )

    @AfterTest
    fun closeDatabase() = cache.database.close()

    @Test
    fun photosAreSearchedInTheLanguageOfTheSettings() = runTest(dispatcher) {
        repository.searchPhotosFlow(SearchPhotosQuery("sea")).shownItems()
        settings.settings.value = UserSettings(languageTag = "en")
        repository.searchPhotosFlow(SearchPhotosQuery("sea")).shownItems()

        assertEquals(listOf<String?>("ru", "en"), remote.languages)
    }

    @Test
    fun sameTextInAnotherCaseIsNotAskedForAgain() = runTest(dispatcher) {
        repository.searchPhotosFlow(SearchPhotosQuery("sea")).shownItems()

        val again = repository.searchPhotosFlow(SearchPhotosQuery(" Sea ")).shownItems()

        assertEquals(listOf("a"), again.map { it.id })
        assertEquals(1, remote.languages.size)
    }

    @Test
    fun filteredSearchIsKeptApart() = runTest(dispatcher) {
        repository.searchPhotosFlow(SearchPhotosQuery("sea")).shownItems()
        remote.photos = listOf(photo("blue"))

        val filtered = repository.searchPhotosFlow(SearchPhotosQuery("sea", color = PhotoColor.Blue)).shownItems()

        assertEquals(listOf("blue"), filtered.map { it.id })
    }

    @Test
    fun foundCollectionsAreShown() = runTest(dispatcher) {
        assertEquals(listOf("7"), repository.searchCollectionsFlow("sea").shownItems().map { it.id })
    }

    /** The search sends a short form without the biography: a profile opened before must not lose it. */
    @Test
    fun foundUserKeepsTheDetailsOfTheSavedProfile() = runTest(dispatcher) {
        cache.store.saveCurrentUser(SampleData.currentUser)
        remote.users = listOf(user(id = SampleData.currentUser.id, username = "jane", name = "Jane Renamed"))

        val found = repository.searchUsersFlow("jane").shownItems().single()

        assertEquals(SampleData.currentUser.bio, found.bio)
        assertEquals("Jane Renamed", found.name)
        assertEquals(SampleData.currentUser.id, cache.database.userDao().getCurrent()?.id)
    }
}

private class FakeSearchRemoteDataSource : SearchRemoteDataSource {
    var photos: List<Photo> = listOf(photo("a"))
    var users: List<User> = emptyList()

    /** The language of every search for photos, in order. */
    val languages = mutableListOf<String?>()

    override suspend fun searchPhotos(
        query: SearchPhotosQuery,
        languageTag: String?,
        page: Int,
        size: Int
    ): Response<List<Photo>> {
        if (page == 1) languages += languageTag
        return firstPage(page, photos)
    }

    override suspend fun searchCollections(query: String, page: Int, size: Int): Response<List<PhotoCollection>> =
        firstPage(page, listOf(collection(id = "7")))

    override suspend fun searchUsers(query: String, page: Int, size: Int): Response<List<User>> =
        firstPage(page, users)

    private fun <T> firstPage(page: Int, items: List<T>): Response<List<T>> =
        if (page == 1) Response.Success(items) else Response.Error(ResponseError(message = "no page $page"))
}