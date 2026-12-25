package org.kimoteru.wallify.core.data.repository

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.data.cache.FakeAppDispatchers
import org.kimoteru.wallify.core.data.stats.RequestStatsLocalDataSource
import org.kimoteru.wallify.core.model.stats.EndpointStat
import org.kimoteru.wallify.core.model.stats.RateLimit
import org.kimoteru.wallify.core.model.stats.RequestStats
import org.kimoteru.wallify.core.network.stats.RequestRecord
import org.kimoteru.wallify.core.network.stats.RequestStatsCollector
import org.kimoteru.wallify.core.testing.fake.FakeTimeProvider
import org.kimoteru.wallify.core.testing.fake.FakeTimeZoneProvider

@OptIn(ExperimentalCoroutinesApi::class)
class RequestStatsRepositoryImplTest {

    private val hour = 1.hours.inWholeMilliseconds
    private val collector = FakeCollector()
    private val local = FakeLocal()

    @Test
    fun limitOfAnEarlierHourIsAnEstimateOfTheFullOne() = runTest {
        val repository = repository(saved = savedLimit(remaining = 7), nowMillis = hour + 5.minutes.inWholeMilliseconds)

        val rateLimit = repository.stats.value.rateLimit!!

        assertTrue(rateLimit.isEstimated)
        assertEquals(rateLimit.limit, rateLimit.remaining)
    }

    @Test
    fun limitOfTheCurrentHourStaysExact() = runTest {
        val repository = repository(saved = savedLimit(remaining = 7), nowMillis = 5.minutes.inWholeMilliseconds)

        val rateLimit = repository.stats.value.rateLimit!!

        assertFalse(rateLimit.isEstimated)
        assertEquals(7, rateLimit.remaining)
    }

    @Test
    fun headersOfTheNextAnswerReplaceTheEstimate() = runTest {
        val repository = repository(saved = savedLimit(remaining = 7), nowMillis = hour + 5.minutes.inWholeMilliseconds)

        collector.records.tryEmit(RequestRecord(endpoint = "GET /photos", rateLimit = 50, rateLimitRemaining = 41))

        val rateLimit = repository.stats.value.rateLimit!!
        assertFalse(rateLimit.isEstimated)
        assertEquals(41, rateLimit.remaining)
        assertEquals(50, rateLimit.limit)
    }

    @Test
    fun answerWithoutHeadersKeepsTheEstimate() = runTest {
        val repository = repository(saved = savedLimit(remaining = 7), nowMillis = hour + 5.minutes.inWholeMilliseconds)

        collector.records.tryEmit(RequestRecord(endpoint = "GET /photos", rateLimit = null, rateLimitRemaining = null))

        val rateLimit = repository.stats.value.rateLimit!!
        assertTrue(rateLimit.isEstimated)
        assertEquals(rateLimit.limit, rateLimit.remaining)
    }

    @Test
    fun everyRequestIsCountedAndTheBusiestEndpointComesFirst() = runTest {
        val repository = repository(saved = RequestStats.Empty, nowMillis = 0)

        listOf("GET /me", "GET /photos", "GET /photos").forEach { endpoint -> record(endpoint) }

        val stats = repository.stats.value
        assertEquals(3, stats.total)
        assertEquals(listOf(EndpointStat("GET /photos", 2), EndpointStat("GET /me", 1)), stats.endpoints)
        assertEquals(3, repository.lastDays(stats, days = 1).single().count)
    }

    @Test
    fun burstOfRequestsIsSavedOnce() = runTest {
        val repository = repository(saved = RequestStats.Empty, nowMillis = 0)
        repeat(3) { record("GET /photos") }
        assertEquals(0, local.writes)

        advanceTimeBy(1.minutes)

        assertEquals(1, local.writes)
        assertEquals(repository.stats.value, local.saved)
    }

    @Test
    fun resetForgetsTheCountersAndKeepsTheLimit() = runTest {
        val repository = repository(saved = savedLimit(remaining = 7), nowMillis = 5.minutes.inWholeMilliseconds)
        record("GET /photos")

        repository.reset()

        assertEquals(savedLimit(remaining = 7), repository.stats.value)
        assertEquals(savedLimit(remaining = 7), local.saved)
    }

    @Test
    fun countersThatCannotBeReadStartAnew() = runTest {
        local.readError = IllegalStateException("broken file")
        val repository = repository(saved = savedLimit(remaining = 7), nowMillis = 0)

        record("GET /photos")

        assertEquals(1, repository.stats.value.total)
    }

    private fun record(endpoint: String) {
        collector.records.tryEmit(RequestRecord(endpoint = endpoint, rateLimit = null, rateLimitRemaining = null))
    }

    private fun savedLimit(remaining: Int) = RequestStats(
        rateLimit = RateLimit(limit = 50, remaining = remaining, receivedAtMillis = 1_000L)
    )

    private fun TestScope.repository(saved: RequestStats, nowMillis: Long) = RequestStatsRepositoryImpl(
        local = local.also { it.saved = saved },
        collector = collector,
        dispatchers = FakeAppDispatchers(UnconfinedTestDispatcher(testScheduler)),
        time = FakeTimeProvider(now = nowMillis),
        timeZone = FakeTimeZoneProvider(),
        scope = backgroundScope
    )
}

private class FakeLocal : RequestStatsLocalDataSource {
    var saved = RequestStats.Empty
    var readError: Exception? = null
    var writes = 0

    override suspend fun read(): RequestStats {
        readError?.let { throw it }
        return saved
    }

    override suspend fun write(stats: RequestStats) {
        writes++
        saved = stats
    }
}

private class FakeCollector : RequestStatsCollector {
    override val records = MutableSharedFlow<RequestRecord>(extraBufferCapacity = 8)

    override fun onRequest(record: RequestRecord) {
        records.tryEmit(record)
    }
}