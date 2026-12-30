package org.kimoteru.wallify.core.data.cache

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.data.prefs.FakeDataStorePrefs
import org.kimoteru.wallify.core.testing.fake.FakeTimeProvider

class RequestBudgetTest {

    private val preferences = FakeDataStorePrefs()
    private val time = FakeTimeProvider(now = 10.hours.inWholeMilliseconds)
    private val budget = RequestBudget(preferences = preferences, time = time)

    @Test
    fun `five background requests fit into an hour and no more`() = runTest {
        assertEquals(List(5) { true } + false, List(6) { budget.tryTake() })
    }

    @Test
    fun `next hour starts anew`() = runTest {
        repeat(6) { budget.tryTake() }

        time.now += 59.minutes.inWholeMilliseconds
        assertFalse(budget.tryTake())

        time.now += 1.minutes.inWholeMilliseconds
        assertTrue(budget.tryTake())
    }

    @Test
    fun `needed requests are always sent but leave less for the background`() = runTest {
        repeat(7) { budget.take() }

        assertFalse(budget.tryTake())
    }

    @Test
    fun `restart of the app does not give the hour again`() = runTest {
        repeat(5) { budget.tryTake() }

        assertFalse(RequestBudget(preferences = preferences, time = time).tryTake())
    }

    @Test
    fun `requests at the same moment do not share one place`() = runTest {
        val answers = List(20) { async { budget.tryTake() } }.awaitAll()

        assertEquals(5, answers.count { it })
    }
}