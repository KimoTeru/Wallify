package org.kimoteru.wallify.core.data.window

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.kimoteru.wallify.core.datastore.prefs.DataStorePrefs
import org.kimoteru.wallify.core.model.window.WindowGeometry
import org.kimoteru.wallify.core.model.window.WindowPlacementMode

class DataStoreWindowStateDataSourceTest {

    private val prefs = FakeDataStorePrefs()
    private val source = DataStoreWindowStateDataSource(prefs, Json)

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
        prefs.save(stringPreferencesKey("window_geometry"), "{not json")

        assertNull(source.read())
    }
}

@Suppress("UNCHECKED_CAST")
private class FakeDataStorePrefs : DataStorePrefs {
    private val values = mutableMapOf<String, Any?>()

    override fun <T> getFlow(key: Preferences.Key<T>, defValue: T): Flow<T> =
        flowOf(values[key.name] as T? ?: defValue)

    override fun <T> getNullableFlow(key: Preferences.Key<T>): Flow<T?> = flowOf(values[key.name] as T?)

    override suspend fun <T> get(key: Preferences.Key<T>, defValue: T): T = values[key.name] as T? ?: defValue

    override suspend fun <T> getNullable(key: Preferences.Key<T>): T? = values[key.name] as T?

    override suspend fun <T> save(key: Preferences.Key<T>, value: T) {
        values[key.name] = value
    }

    override suspend fun <T> remove(key: Preferences.Key<T>) {
        values.remove(key.name)
    }
}