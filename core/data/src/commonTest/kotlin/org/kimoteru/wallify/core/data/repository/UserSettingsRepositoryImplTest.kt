package org.kimoteru.wallify.core.data.repository

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.data.cache.FakeAppDispatchers
import org.kimoteru.wallify.core.data.settings.UserSettingsLocalDataSource
import org.kimoteru.wallify.core.model.settings.ThemeMode
import org.kimoteru.wallify.core.model.settings.UserSettings

@OptIn(ExperimentalCoroutinesApi::class)
class UserSettingsRepositoryImplTest {

    private val local = FakeUserSettingsLocal()
    private val repository = UserSettingsRepositoryImpl(local, FakeAppDispatchers())

    @Test
    fun changeKeepsTheOtherFields() = runTest {
        local.settings.value = UserSettings(photoColumns = 3)

        repository.update { settings -> settings.copy(themeMode = ThemeMode.Night) }

        assertEquals(UserSettings(themeMode = ThemeMode.Night, photoColumns = 3), local.settings.value)
    }

    @Test
    fun changesMadeAtOnceAreAllSaved() = runTest {
        val readGate = CompletableDeferred<Unit>()
        local.readGate = readGate

        val theme = launch { repository.update { settings -> settings.copy(themeMode = ThemeMode.Night) } }
        val columns = launch { repository.update { settings -> settings.copy(photoColumns = 3) } }
        runCurrent()
        readGate.complete(Unit)
        joinAll(theme, columns)

        assertEquals(UserSettings(themeMode = ThemeMode.Night, photoColumns = 3), local.settings.value)
    }

    @Test
    fun savedSettingsAreReadOnceAndObserved() = runTest {
        local.settings.value = UserSettings(photoColumns = 3)

        assertEquals(Response.Success(UserSettings(photoColumns = 3)), repository.get())
        assertEquals(UserSettings(photoColumns = 3), repository.observe().first())
    }

    @Test
    fun failedWriteIsAnError() = runTest {
        local.writeError = IllegalStateException("disk is full")

        val response = repository.update { settings -> settings.copy(photoColumns = 3) }

        assertIs<Response.Error>(response)
    }
}

private class FakeUserSettingsLocal : UserSettingsLocalDataSource {
    val settings = MutableStateFlow(UserSettings.Default)

    /** Holds every read after it took the value, so two changes made at once overlap. */
    var readGate: CompletableDeferred<Unit>? = null
    var writeError: Exception? = null

    override fun observe(): Flow<UserSettings> = settings

    override suspend fun read(): UserSettings {
        val current = settings.value
        readGate?.await()
        return current
    }

    override suspend fun write(settings: UserSettings) {
        writeError?.let { throw it }
        this.settings.value = settings
    }
}