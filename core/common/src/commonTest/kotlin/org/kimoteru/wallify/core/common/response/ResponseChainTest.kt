package org.kimoteru.wallify.core.common.response

import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class ResponseChainTest {

    private val failure = ResponseError(message = "down", code = 500)
    private val calls = mutableListOf<String>()

    @Test
    fun onlyTheMatchingHandlerIsCalled() = runTest {
        val success: Response<Int> = Response.Success(1)
        val error: Response<Int> = failure.toErrorResponse()

        listOf(success, error).forEach { response ->
            response.onSuccess { calls += "success $it" }.onError { calls += "error ${it.message}" }
            response.handleResponse(
                onSuccess = { calls += "handled $it" },
                onError = { calls += "handled ${it.message}" }
            )
            response.handleResponse()
        }

        assertEquals(listOf("success 1", "handled 1", "error down", "handled down"), calls)
        assertEquals(1, success.getOrNull())
        assertNull(error.getSuccessOrNull())
        assertEquals(error, error.flatMap { Response.Success(it) })
    }

    @Test
    fun longChainGivesAllItsValues() = runTest {
        val first: Response<Int> = Response.Success(1)

        val three = combineResponse(first, { Response.Success(2) }, { _, _ -> Response.Success(3) }) { a, b, c ->
            listOf(a, b, c)
        }
        val four = combineResponse(
            first,
            { Response.Success(2) },
            { _, _ -> Response.Success(3) },
            { _, _, _ -> Response.Success(4) }
        ) { a, b, c, d -> listOf(a, b, c, d) }
        val five = combineResponse(
            first,
            { Response.Success(2) },
            { _, _ -> Response.Success(3) },
            { _, _, _ -> Response.Success(4) },
            { _, _, _, _ -> Response.Success(5) }
        ) { a, b, c, d, e -> listOf(a, b, c, d, e) }

        assertEquals(listOf(3, 4, 5), listOf(three, four, five).map { it.getOrNull()?.size })
        assertEquals(listOf(1, 2, 3, 4, 5), five.getOrNull())
    }

    @Test
    fun secondFailureIsReturnedWhenTheFirstOneIsFine() {
        val answer = combineResponses(Response.Success(1), failure.toErrorResponse()) { a: Int, b: Int -> a + b }

        assertEquals(failure.toErrorResponse(), answer)
    }

    @Test
    fun cancellationIsNeverAnError() = runTest {
        assertFailsWith<CancellationException> { responseOf { throw CancellationException("left") } }
        assertFailsWith<CancellationException> { detailed(1).map { throw CancellationException("left") } }
        assertFailsWith<CancellationException> {
            detailed(1).map(success = { throw CancellationException("left") }, error = { it })
        }
    }

    @Test
    fun responsesBecomeResourcesAfterLoading() = runTest {
        val resources = flowOf(Response.Success(1), failure.toErrorResponse()).asResourceFlow().toList()

        assertEquals(listOf(Resource.Loading, Resource.Success(1), Resource.Error(failure)), resources)
        val broken = flow<Int> { throw IllegalStateException() }.asResource().toList()
        assertEquals<List<Resource<Int>>>(
            listOf(Resource.Loading, Resource.Error(ResponseError("Unknown error"))),
            broken
        )
    }

    @Test
    fun detailedResponseIsMappedByItsKind() = runTest {
        val error: DetailedResponse<Int, String> = DetailedResponse.Error("taken")
        val message: DetailedResponse<Int, String> = DetailedResponse.ErrorMessage("down")

        assertEquals<Any>(DetailedResponse.Success("1"), detailed(1).map(success = { "$it" }, error = { it.length }))
        assertEquals<Any>(DetailedResponse.Error(5), error.map(success = { "$it" }, error = { it.length }))
        assertEquals<Any>(message, message.map(success = { "$it" }, error = { it.length }))
        assertEquals<Any>(message, message.map { it + 1 })
        assertEquals<Any>(DetailedResponse.ErrorMessage("bad"), detailed(1).map { error("bad") })
        assertEquals<Any>(
            DetailedResponse.ErrorMessage("bad"),
            detailed(1).map(success = { error("bad") }, error = { it })
        )
    }

    @Test
    fun detailedResponseCallsItsHandler() = runTest {
        val responses = listOf(detailed(1), DetailedResponse.Error("taken"), DetailedResponse.ErrorMessage("down"))

        responses.forEach { response ->
            response.onSuccess { calls += "success $it" }.onError { calls += "error $it" }
            response.handleDetailedResponse(
                onSuccess = { calls += "handled $it" },
                onError = { calls += "handled $it" },
                onErrorMessage = { calls += "message $it" }
            )
            response.handleDetailedResponse()
        }
        assertEquals(listOf("success 1", "handled 1", "error taken", "handled taken", "message down"), calls)

        calls.clear()
        responses.last().handleDetailedResponse(onError = { calls += it }, errorMessageReplacer = "replaced")
        responses.last().handleDetailedResponse(onError = { calls += it })
        assertEquals(listOf("replaced"), calls)
    }

    private fun detailed(value: Int): DetailedResponse<Int, String> = DetailedResponse.Success(value)
}