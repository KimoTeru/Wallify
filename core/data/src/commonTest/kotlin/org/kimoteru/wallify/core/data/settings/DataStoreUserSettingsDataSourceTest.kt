package org.kimoteru.wallify.core.data.settings

import androidx.datastore.preferences.core.stringPreferencesKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.kimoteru.wallify.core.data.prefs.FakeDataStorePrefs
import org.kimoteru.wallify.core.model.settings.HapticSettings
import org.kimoteru.wallify.core.model.settings.MotionSettings
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.testing.data.SampleData

class DataStoreUserSettingsDataSourceTest {

    private val key = stringPreferencesKey("user_settings")
    private val preferences = FakeDataStorePrefs()
    private val source = DataStoreUserSettingsDataSource(preferences, Json)

    @Test
    fun savedSettingsAreReadBack() = runTest {
        source.write(SampleData.userSettings)

        assertEquals(SampleData.userSettings, source.read())
    }

    @Test
    fun switchesSavedByAnEarlierVersionKeepTheirValues() = runTest {
        preferences.save(
            key,
            """{"motion":{"transitions":false,"entrances":false,"presses":false,"parallax":false},""" +
                """"haptics":{"presses":false,"choices":false,"gestures":false,"results":false}}"""
        )

        val settings = source.read()

        val motion = MotionSettings(
            isEnabledTransitions = false,
            isEnabledEntrances = false,
            isEnabledPresses = false,
            isEnabledParallax = false
        )
        val haptics = HapticSettings(
            isEnabledPresses = false,
            isEnabledChoices = false,
            isEnabledGestures = false,
            isEnabledResults = false
        )
        assertEquals(motion, settings.motion)
        assertEquals(haptics, settings.haptics)
    }

    @Test
    fun brokenValueReadsAsDefault() = runTest {
        preferences.save(key, "{not json")

        assertEquals(UserSettings.Default, source.read())
    }

    @Test
    fun unknownEnumValueReadsAsDefault() = runTest {
        preferences.save(key, """{"theme_mode":"Sepia"}""")

        assertEquals(UserSettings.Default, source.read())
    }

    @Test
    fun brokenValueDoesNotFailTheFlow() = runTest {
        preferences.save(key, "{not json")

        assertEquals(UserSettings.Default, source.observe().first())
    }
}