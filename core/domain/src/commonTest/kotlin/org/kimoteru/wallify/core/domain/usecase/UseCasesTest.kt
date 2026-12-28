package org.kimoteru.wallify.core.domain.usecase

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers

@OptIn(ExperimentalCoroutinesApi::class)
class UseCasesTest {

    private val dispatchers = object : AppDispatchers {
        override val io = UnconfinedTestDispatcher()
        override val main = io
        override val default = io
        override val unconfined = io
    }

    @Test
    fun useCaseIsCalledLikeAFunction() = runTest {
        val greet = object : UseCase<String, String>() {
            override fun execute(params: String) = "Hi, $params"
        }
        val load = object : SuspendUseCase<Int, Int>(dispatchers) {
            override suspend fun execute(params: Int) = params * 2
        }
        val observe = object : FlowUseCase<Int, Int>(dispatchers) {
            override fun execute(params: Int): Flow<Int> = flowOf(params, params + 1)
        }

        assertEquals("Hi, Jane", greet("Jane"))
        assertEquals(4, load(2))
        assertEquals(listOf(1, 2), observe(1).toList())
    }

    @Test
    fun useCaseWithoutParametersNeedsNone() = runTest {
        val version = object : UseCase<Unit, Int>() {
            override fun execute(params: Unit) = 1
        }
        val load = object : SuspendUseCase<Unit, Int>(dispatchers) {
            override suspend fun execute(params: Unit) = 2
        }
        val observe = object : FlowUseCase<Unit, Int>(dispatchers) {
            override fun execute(params: Unit): Flow<Int> = flowOf(3)
        }

        assertEquals(listOf(1, 2, 3), listOf(version(), load(), observe().toList().single()))
    }
}