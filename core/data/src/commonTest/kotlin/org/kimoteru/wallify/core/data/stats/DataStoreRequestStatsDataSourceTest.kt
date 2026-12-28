package org.kimoteru.wallify.core.data.stats

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.kimoteru.wallify.core.data.prefs.FakeDataStorePrefs
import org.kimoteru.wallify.core.model.stats.RequestStats
import org.kimoteru.wallify.core.testing.data.SampleData

class DataStoreRequestStatsDataSourceTest {

    private val source = DataStoreRequestStatsDataSource(FakeDataStorePrefs(), Json)

    @Test
    fun nothingSavedReadsAsEmpty() = runTest {
        assertEquals(RequestStats.Empty, source.read())
    }

    @Test
    fun savedCountersAreReadBack() = runTest {
        source.write(SampleData.requestStats)

        assertEquals(SampleData.requestStats, source.read())
    }
}