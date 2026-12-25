package org.kimoteru.wallify.core.data.session

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.network.headers.HeadersCollectorRepositoryImpl
import org.kimoteru.wallify.core.network.headers.HeadersRequest
import org.kimoteru.wallify.core.testing.fake.FakeSessionRepository
import org.kimoteru.wallify.core.testing.fake.FakeUserSettingsRepository

@OptIn(ExperimentalCoroutinesApi::class)
class SessionHeadersSynchronizerTest {

    private val headers = HeadersCollectorRepositoryImpl()
    private val settings = FakeUserSettingsRepository(UserSettings(languageTag = "ru"))

    @Test
    fun savedTokenAndLanguageGoIntoTheRequests() = runTest(UnconfinedTestDispatcher()) {
        val session = FakeSessionRepository(token = "one")

        SessionHeadersSynchronizer(session, settings, headers, backgroundScope).start()

        assertEquals(HeadersRequest(languageTag = "ru", authorization = "Bearer one"), headers.headersFlow.value)
    }

    @Test
    fun requestsFollowTheTokenAndTheLanguage() = runTest(UnconfinedTestDispatcher()) {
        val session = FakeSessionRepository(token = "one")
        SessionHeadersSynchronizer(session, settings, headers, backgroundScope).start()

        session.updateAuthToken("two")
        settings.settings.value = UserSettings(languageTag = "en")

        assertEquals(HeadersRequest(languageTag = "en", authorization = "Bearer two"), headers.headersFlow.value)
    }

    /** Without a token the client falls back to the key of the app; an empty `Bearer` would be refused. */
    @Test
    fun missingOrBlankTokenSendsNoAuthorization() = runTest(UnconfinedTestDispatcher()) {
        val session = FakeSessionRepository(token = "one")
        SessionHeadersSynchronizer(session, settings, headers, backgroundScope).start()

        session.updateAuthToken(" ")
        assertEquals(null, headers.headersFlow.value.authorization)

        session.updateAuthToken("two")
        session.clear()
        assertEquals(null, headers.headersFlow.value.authorization)
    }
}