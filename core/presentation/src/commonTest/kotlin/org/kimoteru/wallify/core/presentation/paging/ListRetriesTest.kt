package org.kimoteru.wallify.core.presentation.paging

import kotlin.test.Test
import kotlin.test.assertEquals

class ListRetriesTest {

    private val told = mutableListOf<Set<Long>>()
    private val retries = ListRetries(
        withFailed = { retries, list -> if (list == FAILED) retries + list else retries },
        onChange = { retries -> told += retries }
    )

    @Test
    fun failedListIsKeptUntilItRepeatsItself() {
        retries.add(FAILED)
        retries.remove(FAILED)

        assertEquals(listOf(setOf(FAILED), emptySet()), told)
    }

    @Test
    fun listWhoseFailureIsOverIsNotKept() {
        retries.add(2)

        assertEquals(listOf(emptySet<Long>()), told)
    }

    private companion object {
        const val FAILED = 1L
    }
}