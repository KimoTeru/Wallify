package org.kimoteru.wallify.core.data.window

import androidx.datastore.preferences.core.stringPreferencesKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.kimoteru.wallify.core.data.prefs.FakeDataStorePrefs
import org.kimoteru.wallify.core.model.window.WindowGeometry
import org.kimoteru.wallify.core.model.window.WindowPlacementMode

class DataStoreWindowStateDataSourceTest {

    private val preferences = FakeDataStorePrefs()
    private val source = DataStoreWindowStateDataSource(preferences, Json)

    @Test
    fun nothingSavedReadsAsNull() = runTest {
        assertNull(source.read())
    }

    @Test
    fun savedGeometryIsReadBack() = runTest {
        val geometry = WindowGeometry(width = 1100f, height = 800f, x = 40f, y = 60f)

        source.write(geometry)

        assertEquals(geometry, source.read())
    }

    @Test
    fun unknownPositionStaysNull() = runTest {
        val geometry = WindowGeometry(width = 900f, height = 700f)

        source.write(geometry)

        assertEquals(geometry, source.read())
    }

    @Test
    fun fullscreenPlacementIsKept() = runTest {
        val geometry = WindowGeometry(width = 1100f, height = 800f, placement = WindowPlacementMode.Fullscreen)

        source.write(geometry)

        assertEquals(WindowPlacementMode.Fullscreen, source.read()?.placement)
    }

    @Test
    fun brokenValueReadsAsNull() = runTest {
        preferences.save(stringPreferencesKey("window_geometry"), "{not json")

        assertNull(source.read())
    }
}