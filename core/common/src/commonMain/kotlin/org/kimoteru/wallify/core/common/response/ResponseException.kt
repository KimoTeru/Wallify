package org.kimoteru.wallify.core.common.response

/**
 * A [Response.Error] where a result can only fail by throwing: a page of a paged list (`LoadState.Error`). A flow of
 * saved data does not throw: it emits [Resource.Error].
 */
class ResponseException(
    val error: ResponseError
) : Exception(error.message) {
    val code: Int
        get() = error.code

    val type: ResponseErrorType
        get() = error.type
}

val Throwable.responseError: ResponseError
    get() = (this as? ResponseException)?.error ?: ResponseError(message = message ?: "Unknown error")