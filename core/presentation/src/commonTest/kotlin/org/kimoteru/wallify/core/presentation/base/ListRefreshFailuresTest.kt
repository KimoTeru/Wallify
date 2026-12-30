package org.kimoteru.wallify.core.presentation.base

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.kimoteru.wallify.core.common.response.ResponseError

class ListRefreshFailuresTest {

    private val error = ResponseError(message = "boom", code = 500)

    @Test
    fun sameFailureIsShownOnce() {
        val failures = ListRefreshFailures()

        assertTrue(failures.report(listKey = 1, error = error, hasItems = true))
        assertFalse(failures.report(listKey = 1, error = error, hasItems = true))
    }

    @Test
    fun failureIsShownAgainAfterItIsOver() {
        val failures = ListRefreshFailures()
        failures.report(listKey = 1, error = error, hasItems = true)

        failures.report(listKey = 1, error = null, hasItems = true)

        assertTrue(failures.report(listKey = 1, error = error, hasItems = true))
    }

    @Test
    fun startOfRecreatedCompositionDoesNotEndTheFailure() {
        val failures = ListRefreshFailures()
        failures.report(listKey = 1, error = error, hasItems = true)

        failures.report(listKey = 1, error = null, hasItems = false)

        assertFalse(failures.report(listKey = 1, error = error, hasItems = true))
    }

    @Test
    fun retryIsAddedOnlyForFailedList() {
        val failures = ListRefreshFailures()
        failures.report(listKey = 1, error = error, hasItems = true)

        assertEquals(setOf(1L), failures.addRetry(emptySet(), listKey = 1))
        assertEquals(emptySet(), failures.addRetry(emptySet(), listKey = 2))
    }
}