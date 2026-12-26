package org.kimoteru.wallify.core.common

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchersImpl
import org.kimoteru.wallify.core.common.functional.runIfOrNull

class UtilitiesTest {

    @Test
    fun appWorksOnTheDispatchersOfTheSystem() {
        val dispatchers = AppDispatchersImpl()

        assertSame(Dispatchers.IO, dispatchers.io)
        assertSame<Any>(Dispatchers.Main, dispatchers.main)
        assertSame(Dispatchers.Default, dispatchers.default)
        assertSame(Dispatchers.Unconfined, dispatchers.unconfined)
    }

    @Test
    fun blockRunsOnlyWhenItMay() {
        assertEquals(1, runIfOrNull(condition = true) { 1 })
        assertNull(runIfOrNull(condition = false) { error("must not run") })
    }
}