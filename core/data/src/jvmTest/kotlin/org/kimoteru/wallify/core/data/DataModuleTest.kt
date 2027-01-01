package org.kimoteru.wallify.core.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import org.kimoteru.wallify.core.data.cache.CacheDatabaseCleaner
import org.kimoteru.wallify.core.data.cache.FakeAppDispatchers
import org.kimoteru.wallify.core.data.download.FileDownloader
import org.kimoteru.wallify.core.data.repository.CacheTestEnvironment
import org.kimoteru.wallify.core.data.session.AccountChanges
import org.kimoteru.wallify.core.data.session.SavedUserData
import org.kimoteru.wallify.core.model.settings.AnimationMode
import org.kimoteru.wallify.core.model.settings.ThemeMode
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.network.client.DownloadHttpClient
import org.kimoteru.wallify.core.network.headers.HeadersCollectorRepositoryImpl
import org.kimoteru.wallify.core.network.session.SessionExpiryCollectorImpl
import org.kimoteru.wallify.core.platform.managers.files.JvmCacheDirectoryProvider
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
                fileDownloader = FileDownloader(
                    client = DownloadHttpClient(httpClient),
                    directoryProvider = JvmCacheDirectoryProvider(),
                    dispatchers = dispatchers
                ),
                downloadRepository = FakeDownloadRepository(),
                userRepository = FakeUserRepository(currentUser = SampleData.currentUser),
                requestStatsRepository = FakeRequestStatsRepository(SampleData.requestStats),
                imageCacheManager = images
            ),
            changes = AccountChanges(backgroundScope),
            scope = backgroundScope
        )

        session.clear()
        runCurrent()

        assertEquals(1, images.clearCalls)
    }

    @Test
    fun jsonForgivesUnknownAndMissingFields() {
        val note = module.json().decodeFromString<Note>("""{"text":"lake","from":"a newer version"}""")

        assertEquals(Note(text = "lake", place = null), note)
    }

    @Test
    fun removedChoiceOfTheAnimationsKeepsTheOtherSettings() {
        listOf("Fast", "Normal", "Slow").forEach { removed ->
            val saved = """{"theme_mode":"Night","animation_speed":"$removed"}"""

            assertEquals(UserSettings(themeMode = ThemeMode.Night), module.json().decodeFromString(saved))
        }
    }

    @Test
    fun animationsTurnedOffEarlierStayOff() {
        val settings = module.json().decodeFromString<UserSettings>("""{"animation_speed":"Off"}""")

        assertEquals(AnimationMode.Off, settings.animationMode)
    }

    @Serializable
    private data class Note(val text: String, val place: String?)
}