package org.kimoteru.wallify.core.data.repository

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.data.window.WindowStateLocalDataSource
import org.kimoteru.wallify.core.model.window.WindowGeometry
import org.kimoteru.wallify.core.testing.fake.FakeAppDispatchers

class WindowStateRepositoryImplTest {

    private val dispatcher = StandardTestDispatcher()
    private var saved: WindowGeometry? = null
    private var isBroken = false

    private val repository = WindowStateRepositoryImpl(
        local = object : WindowStateLocalDataSource {
            override suspend fun read(): WindowGeometry? = if (isBroken) error("no file") else saved

            override suspend fun write(geometry: WindowGeometry) {
                if (isBroken) error("no space")
                saved = geometry
            }
        },
        dispatchers = FakeAppDispatchers(dispatcher)
    )

    @Test
    fun windowOpensWhereItWasClosed() = runTest(dispatcher) {
        assertEquals(Response.Success(null), repository.get())

        repository.save(WindowGeometry(width = 1100f, height = 800f))

        assertEquals(Response.Success(WindowGeometry(width = 1100f, height = 800f)), repository.get())
    }

    /** The size of a window is not worth a crash. */
    @Test
    fun brokenStoreIsAnError() = runTest(dispatcher) {
        isBroken = true

        assertIs<Response.Error>(repository.get())
        assertIs<Response.Error>(repository.save(WindowGeometry(width = 1100f, height = 800f)))
    }
}