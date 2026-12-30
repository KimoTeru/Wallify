package org.kimoteru.wallify.core.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.data.cache.CacheDatabaseCleaner
import org.kimoteru.wallify.core.data.cache.FakeAppDispatchers
import org.kimoteru.wallify.core.data.download.FileDownloader
import org.kimoteru.wallify.core.data.repository.CacheTestEnvironment
import org.kimoteru.wallify.core.data.session.AccountChanges
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.network.client.DownloadHttpClient
import org.kimoteru.wallify.core.network.headers.HeadersCollectorRepositoryImpl
import org.kimoteru.wallify.core.network.session.SessionExpiryCollectorImpl
import org.kimoteru.wallify.core.storage.CacheDirectoryProvider
import org.kimoteru.wallify.core.testing.data.SampleData
import org.kimoteru.wallify.core.testing.fake.FakeDownloadRepository
import org.kimoteru.wallify.core.testing.fake.FakeImageCacheManager
import org.kimoteru.wallify.core.testing.fake.FakeRequestStatsRepository
import org.kimoteru.wallify.core.testing.fake.FakeSessionRepository
import org.kimoteru.wallify.core.testing.fake.FakeUserRepository
import org.kimoteru.wallify.core.testing.fake.FakeUserSettingsRepository

/** What the module makes must already work: nobody starts it later. */
@OptIn(ExperimentalCoroutinesApi::class)
class DataModuleTest {

    private val home = TemporaryHome()
    private val dispatcher = UnconfinedTestDispatcher()
    private val dispatchers = FakeAppDispatchers(dispatcher)
    private val cache = CacheTestEnvironment(dispatcher)
    private val httpClient = HttpClient(MockEngine { respond("picture") })
    private val session = FakeSessionRepository(token = SampleData.AUTH_TOKEN)
    private val settings = FakeUserSettingsRepository(UserSettings(languageTag = "ru"))
    private val headers = HeadersCollectorRepositoryImpl()
    private val module = DataModule()

    @AfterTest
    fun closeEverything() {
        httpClient.close()
        cache.database.close()
        home.close()
    }

    @Test
    fun headersFollowTheSessionUntilTheyAreStopped() = runTest(dispatcher) {
        val synchronizer = module.sessionHeadersSynchronizer(session, settings, headers, backgroundScope)
        assertEquals("Bearer ${SampleData.AUTH_TOKEN}", headers.headersFlow.value.authorization)

        synchronizer.stop()
        session.updateAuthToken("two")
        assertEquals("Bearer ${SampleData.AUTH_TOKEN}", headers.headersFlow.value.authorization)
    }

    @Test
    fun refusedTokenEndsTheSession() = runTest(dispatcher) {
        val expiry = SessionExpiryCollectorImpl()
        module.sessionHeadersSynchronizer(session, settings, headers, backgroundScope)
        module.sessionExpiryHandler(headers, expiry, session, backgroundScope)

        expiry.onRejected("Bearer ${SampleData.AUTH_TOKEN}")
        runCurrent()

        assertNull(headers.headersFlow.value.authorization)
    }

    @Test
    fun signOutWipesTheDataOfTheUser() = runTest(dispatcher) {
        val images = FakeImageCacheManager()
        module.sessionDataCleaner(
            session = session,
            databaseCleaner = CacheDatabaseCleaner(
                listDao = cache.database.listDao(),
                photoDao = cache.database.photoDao(),
                userDao = cache.database.userDao(),
                collectionDao = cache.database.collectionDao(),
                topicDao = cache.database.topicDao(),
                statsDao = cache.database.statsDao(),
                time = cache.time
            ),
            fileDownloader = FileDownloader(DownloadHttpClient(httpClient), CacheDirectoryProvider(), dispatchers),
            downloadRepository = FakeDownloadRepository(),
            userRepository = FakeUserRepository(currentUser = SampleData.currentUser),
            requestStatsRepository = FakeRequestStatsRepository(SampleData.requestStats),
            imageCacheManager = images,
            changes = AccountChanges(backgroundScope),
            scope = backgroundScope
        )

        session.clear()
        runCurrent()

        assertEquals(1, images.clearCalls)
    }

    @Test
    fun settingsAreObservedAndChanged() = runTest(dispatcher) {
        val change = module.updateUserSettingsUseCase(settings, dispatchers)

        assertIs<Response.Success<UserSettings>>(change { it.copy(photoColumns = 3) })

        assertEquals(3, module.observeUserSettingsUseCase(settings, dispatchers)(Unit).first().photoColumns)
    }

    @Test
    fun jsonForgivesUnknownAndMissingFields() {
        val note = module.json().decodeFromString<Note>("""{"text":"lake","from":"a newer version"}""")

        assertEquals(Note(text = "lake", place = null), note)
    }

    @Serializable
    private data class Note(val text: String, val place: String?)
}