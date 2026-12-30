package org.kimoteru.wallify.core.data.repository

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.data.cache.FakeAppDispatchers
import org.kimoteru.wallify.core.data.prefs.FakeDataStorePrefs

class SessionRepositoryImplTest {

    private val preferences = FakeDataStorePrefs()
    private val repository = SessionRepositoryImpl(preferences, FakeAppDispatchers())

    @Test
    fun savedTokenIsThereForTheNextStart() = runTest {
        repository.updateAuthToken("token")

        assertEquals("token", SessionRepositoryImpl(preferences, FakeAppDispatchers()).authToken.first())
    }

    @Test
    fun blankTokenIsNoSession() = runTest {
        repository.updateAuthToken("token")

        repository.updateAuthToken(" ")

        assertNull(repository.authToken.first())
    }

    @Test
    fun clearedSessionHasNoToken() = runTest {
        repository.updateAuthToken("token")

        repository.clear()

        assertNull(repository.authToken.first())
    }
}