package org.kimoteru.wallify.core.data.repository

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.common.response.successData
import org.kimoteru.wallify.core.data.cache.FakeAppDispatchers
import org.kimoteru.wallify.core.data.cache.ListKeys
import org.kimoteru.wallify.core.data.remote.CollectionRemoteDataSource
import org.kimoteru.wallify.core.data.session.AccountChanges
import org.kimoteru.wallify.core.model.collection.CollectionPhotoChange
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.PhotosOrder
import org.kimoteru.wallify.core.testing.data.collection
import org.kimoteru.wallify.core.testing.data.photo

class CollectionRepositoryImplTest {

    private val cache = CacheTestEnvironment()
    private val remote = FakeCollectionRemoteDataSource()
    private val collectionDao = cache.database.collectionDao()
    private val photoDao = cache.database.photoDao()
    private val appScope = CoroutineScope(SupervisorJob())
    private val repository = CollectionRepositoryImpl(
        collectionRemoteDataSource = remote,
        collectionDao = collectionDao,
        photoDao = photoDao,
        cacheLoader = cache.loader,
        cacheStore = cache.store,
        dispatchers = FakeAppDispatchers(),
        changes = AccountChanges(appScope)
    )

    @AfterTest
    fun closeDatabase() = cache.database.close()

    @Test
    fun listsAreLoadedAndReadFromTheDatabase() = runTest {
        remote.collections = Response.Success(listOf(collection(id = "1"), collection(id = "2")))
        remote.photos = Response.Success(listOf(photo("a")))

        assertEquals(listOf("1", "2"), repository.getCollectionsFlow().shownItems().map { it.id })
        assertEquals(
            listOf("a"),
            repository.getCollectionPhotosFlow("1", orientation = null, order = null).shownItems().map { it.id }
        )
        assertEquals("Collection 1", savedTitle(id = "1"))
    }

    @Test
    fun collectionAndTheRelatedOnesAreLoadedForItsScreen() = runTest {
        remote.collection = Response.Success(collection(id = "1", title = "Sea"))
        remote.collections = Response.Success(listOf(collection(id = "2")))

        assertEquals("Sea", repository.getCollectionFlow("1").successData().first().title)
        assertEquals(
            listOf("2"),
            repository.getRelatedCollectionsFlow("1").successData().first { it.isNotEmpty() }.map { it.id }
        )
    }

    @Test
    fun createdCollectionIsSavedAndTheListsAreLoadedAgain() = runTest {
        cache.store.saveCollectionList(USER_LIST, listOf(collection(id = "1")))
        assertTrue(isListFresh())
        remote.collection = Response.Success(collection(id = "2", title = "New"))

        repository.createCollection(title = "New")

        assertEquals("New", savedTitle(id = "2"))
        assertFalse(isListFresh())
    }

    @Test
    fun rejectedCollectionChangesNothing() = runTest {
        cache.store.saveCollectionList(USER_LIST, listOf(collection(id = "1")))
        remote.collection = Response.Error(FORBIDDEN)

        assertIs<Response.Error>(repository.updateCollection(id = "1", title = "New"))

        assertEquals("Collection 1", savedTitle(id = "1"))
        assertTrue(isListFresh())
    }

    @Test
    fun deletedCollectionIsGoneFromTheDatabase() = runTest {
        cache.store.saveCollectionList(USER_LIST, listOf(collection(id = "1")))

        repository.deleteCollection(id = "1")

        assertNull(savedTitle(id = "1"))
        assertFalse(isListFresh())
    }

    @Test
    fun removalSentBeforeTheScreenWasClosedStillLeavesTheDatabase() = runTest {
        cache.store.saveCollectionList(USER_LIST, listOf(collection(id = "1")))
        val answer = CompletableDeferred<Response<Unit>>()
        remote.deletion = { answer.await() }
        val screen = launch(UnconfinedTestDispatcher(testScheduler)) { repository.deleteCollection(id = "1") }

        screen.cancel()
        answer.complete(Response.Success(Unit))
        appScope.coroutineContext.job.children.flatMap { it.children }.forEach { change -> change.join() }

        assertNull(savedTitle(id = "1"))
    }

    @Test
    fun photoRemembersTheCollectionsItIsIn() = runTest {
        cache.store.savePhoto(photo("a", collectionIds = listOf("7")))
        remote.change = Response.Success(CollectionPhotoChange(photo = photo("a"), collection = collection(id = "1")))

        repository.addPhotoToCollection(collectionId = "1", photoId = "a")
        assertEquals(listOf("7", "1"), photoDao.get("a")?.currentUserCollectionIds)

        repository.removePhotoFromCollection(collectionId = "1", photoId = "a")
        assertEquals(listOf("7"), photoDao.get("a")?.currentUserCollectionIds)
    }

    private suspend fun savedTitle(id: String): String? = collectionDao.observe(id).first()?.title

    private suspend fun isListFresh(): Boolean = cache.loader.isFresh(USER_LIST, ttl = 1.hours)

    private companion object {
        val USER_LIST = ListKeys.userCollections("jane")
        val FORBIDDEN = ResponseError(message = "forbidden", code = 403)
    }
}

private class FakeCollectionRemoteDataSource : CollectionRemoteDataSource {
    var collection: Response<PhotoCollection> = notSet()
    var change: Response<CollectionPhotoChange> = notSet()
    var collections: Response<List<PhotoCollection>> = notSet()
    var photos: Response<List<Photo>> = notSet()

    /** The answer to a removal; a test may hold it back. */
    var deletion: suspend () -> Response<Unit> = { Response.Success(Unit) }

    override suspend fun getCollections(page: Int, size: Int): Response<List<PhotoCollection>> = collections

    override suspend fun getCollection(id: String): Response<PhotoCollection> = collection

    override suspend fun getCollectionPhotos(
        id: String,
        page: Int,
        size: Int,
        orientation: PhotoOrientation?,
        order: PhotosOrder?
    ): Response<List<Photo>> = photos

    override suspend fun getRelatedCollections(id: String): Response<List<PhotoCollection>> = collections

    override suspend fun createCollection(
        title: String,
        description: String?,
        isPrivate: Boolean?
    ): Response<PhotoCollection> = collection

    override suspend fun updateCollection(
        id: String,
        title: String?,
        description: String?,
        isPrivate: Boolean?
    ): Response<PhotoCollection> = collection

    override suspend fun deleteCollection(id: String): Response<Unit> = deletion()

    override suspend fun addPhotoToCollection(collectionId: String, photoId: String): Response<CollectionPhotoChange> =
        change

    override suspend fun removePhotoFromCollection(
        collectionId: String,
        photoId: String
    ): Response<CollectionPhotoChange> = change

    private fun notSet() = Response.Error(ResponseError(message = "The test has set no answer"))
}