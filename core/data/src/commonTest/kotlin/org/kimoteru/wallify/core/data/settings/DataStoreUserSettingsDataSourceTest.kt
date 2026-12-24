package org.kimoteru.wallify.core.data.settings

import androidx.datastore.preferences.core.stringPreferencesKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.kimoteru.wallify.core.data.prefs.FakeDataStorePrefs
import org.kimoteru.wallify.core.model.settings.ThemeMode
import org.kimoteru.wallify.core.model.settings.UserSettings

class DataStoreUserSettingsDataSourceTest {

    private val key = stringPreferencesKey("user_settings")
    private val prefs = FakeDataStorePrefs()
    private val source = DataStoreUserSettingsDataSource(prefs, Json)

    @Test
    fun savedSettingsAreReadBack() = runTest {
        val settings = UserSettings(themeMode = ThemeMode.Night, photoColumns = 3)

        source.write(settings)

        assertEquals(settings, source.read())
    }

    @Test
    fun brokenValueReadsAsDefault() = runTest {
        prefs.save(key, "{not json")

        assertEquals(UserSettings.Default, source.read())
    }

    @Test
    fun unknownEnumValueReadsAsDefault() = runTest {
        prefs.save(key, """{"theme_mode":"Sepia"}""")

        assertEquals(UserSettings.Default, source.read())
    }

    @Test
    fun brokenValueDoesNotFailTheFlow() = runTest {
        prefs.save(key, "{not json")

        assertEquals(UserSettings.Default, source.observe().first())
    }
}