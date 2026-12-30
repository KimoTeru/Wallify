package org.kimoteru.wallify.core.data.session

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.data.TemporaryHome
import org.kimoteru.wallify.core.data.cache.CacheDatabaseCleaner
import org.kimoteru.wallify.core.data.cache.FakeAppDispatchers
import org.kimoteru.wallify.core.data.download.FileDownloader
import org.kimoteru.wallify.core.data.repository.CacheTestEnvironment
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.stats.RequestStats
import org.kimoteru.wallify.core.network.client.DownloadHttpClient
import org.kimoteru.wallify.core.platform.managers.files.CacheDirectoryProvider
import org.kimoteru.wallify.core.platform.managers.image.ImageCacheManager
import org.kimoteru.wallify.core.testing.data.SampleData
import org.kimoteru.wallify.core.testing.data.photo
import org.kimoteru.wallify.core.testing.fake.FakeDownloadRepository
import org.kimoteru.wallify.core.testing.fake.FakeImageCacheManager
import org.kimoteru.wallify.core.testing.fake.FakeRequestStatsRepository
import org.kimoteru.wallify.core.testing.fake.FakeSessionRepository
import org.kimoteru.wallify.core.testing.fake.FakeUserRepository

@OptIn(ExperimentalCoroutinesApi::class)
class SessionDataCleanerTest {

    private val home = TemporaryHome()
    private val dispatcher = UnconfinedTestDispatcher()
    private val cache = CacheTestEnvironment(dispatcher)
    private val session = FakeSessionRepository(token = SampleData.AUTH_TOKEN)
    private val userRepository = FakeUserRepository(currentUser = SampleData.currentUser)
    private val requestStatsRepository = FakeRequestStatsRepository(SampleData.requestStats)
    private val imageCacheManager = FakeImageCacheManager()
    private val downloadRepository = FakeDownloadRepository()
    private val httpClient = HttpClient(MockEngine) {
        engine {
            dispatcher = this@SessionDataCleanerTest.dispatcher
            addHandler { respond("picture") }
        }
    }
    private val fileDownloader = FileDownloader(
        client = DownloadHttpClient(httpClient),
        directoryProvider = CacheDirectoryProvider(),
        dispatchers = FakeAppDispatchers(dispatcher)
    )

    @AfterTest
    fun closeEverything() {
        httpClient.close()
        cache.database.close()
        home.close()
    }

    @Test
    fun signOutWipesEverythingOfTheUser() = runTest(dispatcher) {
        saveData()
        cleaner(backgroundScope).start()

        session.clear()

        assertWiped()
        assertEquals(1, imageCacheManager.clearCalls)
    }

    @Test
    fun signedInUserKeepsTheData() = runTest(dispatcher) {
        saveData()

        cleaner(backgroundScope).start()
        session.updateAuthToken("renewed")
        runCurrent()

        assertNotNull(cache.database.photoDao().get("lake"))
        assertNotNull(userRepository.currentUser.value)
        assertEquals(1, home.files().size)
        assertEquals(0, imageCacheManager.clearCalls)
    }

    /** The app was closed in the middle of a wipe. */
    @Test
    fun wipeStoppedHalfwayIsFinishedByTheNextStart() = runTest(dispatcher) {
        saveData()
        session.clear()
        val stuck = object : ImageCacheManager {
            override suspend fun clear() = awaitCancellation()
        }
        val stopped = cleaner(backgroundScope, images = stuck)
        stopped.start()
        runCurrent()
        stopped.stop()
        assertEquals(SampleData.requestStats, requestStatsRepository.stats.value)

        cleaner(backgroundScope).start()

        assertWiped()
        assertEquals(1, imageCacheManager.clearCalls)
    }

    @Test
    fun startWithoutASessionWipesWhatIsLeft() = runTest(dispatcher) {
        saveData()
        session.clear()

        cleaner(backgroundScope).start()

        assertWiped()
    }

    @Test
    fun failingStepDoesNotStopTheOthers() = runTest(dispatcher) {
        saveData()
        val broken = object : ImageCacheManager {
            override suspend fun clear() = error("the folder is locked")
        }
        cleaner(backgroundScope, images = broken).start()

        session.clear()

        assertWiped()
    }

    @Test
    fun changeAnsweredAfterSignOutIsNotSaved() = runTest(dispatcher) {
        val changes = AccountChanges(backgroundScope)
        val answer = CompletableDeferred<Unit>()
        cleaner(backgroundScope, changes = changes).start()
        val screen = launch {
            changes.await(dispatcher) {
                answer.await()
                cache.store.savePhoto(photo("lake"))
            }
        }

        session.clear()
        runCurrent()
        answer.complete(Unit)
        runCurrent()

        assertNull(cache.database.photoDao().get("lake"))
        assertTrue(screen.isCancelled)
    }

    /** The list keeps the photo from being pruned at the start as one that nothing shows. */
    private suspend fun saveData() {
        cache.store.savePhotoList(listKey = "photos:test", photos = listOf(photo("lake")))
        fileDownloader.getOrDownload(url = "https://images.example.com/lake.jpg", name = "lake")
        downloadRepository.start(photo("lake"), ImageQuality.High)
    }

    private suspend fun TestScope.assertWiped() {
        runCurrent()
        assertNull(cache.database.photoDao().get("lake"))
        assertNull(userRepository.currentUser.value)
        assertTrue(home.files().isEmpty())
        assertTrue(downloadRepository.downloads.value.isEmpty())
        assertEquals(RequestStats(rateLimit = SampleData.requestStats.rateLimit), requestStatsRepository.stats.value)
    }

    private fun cleaner(
        scope: CoroutineScope,
        images: ImageCacheManager = imageCacheManager,
        changes: AccountChanges = AccountChanges(scope)
    ) = SessionDataCleaner(
        session = session,
        savedData = SavedUserData(
            databaseCleaner = CacheDatabaseCleaner(
                listDao = cache.database.listDao(),
                photoDao = cache.database.photoDao(),
                userDao = cache.database.userDao(),
                collectionDao = cache.database.collectionDao(),
                topicDao = cache.database.topicDao(),
                statsDao = cache.database.statsDao(),
                time = cache.time
            ),
            fileDownloader = fileDownloader,
            downloadRepository = downloadRepository,
            userRepository = userRepository,
            requestStatsRepository = requestStatsRepository,
            imageCacheManager = images
        ),
        changes = changes,
        scope = scope
    )
}