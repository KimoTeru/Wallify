package org.kimoteru.wallify.core.common.response

import kotlinx.coroutines.CancellationException

/**
 * Failure of a data operation. [code] is the HTTP status or [DEBUG_ERROR_CODE]; [isRateLimited] is set by the network
 * layer when the backend reports the exhausted request limit with a status that means something else too (403).
 */
data class ResponseError(
    val message: String,
    val code: Int = DEBUG_ERROR_CODE,
    val isRateLimited: Boolean = false
) {
    /** Kind of the failure, for the screen to pick its text. */
    val type: ResponseErrorType
        get() = ResponseErrorType.of(code, isRateLimited)

    /** The backend does not accept the session token (or its absence): the user has to sign in again. */
    val isUnauthorized: Boolean
        get() = type == ResponseErrorType.Unauthorized

    companion object {
        /** Code of a failure without an answer of the backend: no network or a thrown exception. */
        const val DEBUG_ERROR_CODE = -1

        /** HTTP status of a request the backend refuses without a valid session token. */
        const val UNAUTHORIZED_CODE = 401

        /** The sign-in cannot receive its answer: another program holds the return address of the computer. */
        const val RETURN_ADDRESS_BUSY_CODE = -2
    }
}

/** The result of a data operation, the only result type of the app. */
sealed class Response<out T> {
    /** The operation worked and gave [data]. */
    data class Success<T>(val data: T) : Response<T>()

    /** The operation failed, [errorData] says why. */
    data class Error(val errorData: ResponseError) : Response<Nothing>()
}

/** Turns the data of a success into another value, an error passes as it is. */
suspend fun <T, R> Response<T>.map(
    successTransform: suspend (T) -> R
): Response<R> = when (this) {
    is Response.Success -> Response.Success(successTransform(data))
    is Response.Error -> this
}

/** Goes on with a second operation that may fail too, only after a success. */
suspend fun <T, R> Response<T>.flatMap(
    transform: suspend (T) -> Response<R>
): Response<R> = when (this) {
    is Response.Success -> transform(data)
    is Response.Error -> this
}

/** Runs [onSuccess] with the data of a success and gives the same result on. */
suspend fun <T> Response<T>.onSuccess(
    onSuccess: suspend (T) -> Unit
): Response<T> {
    if (this is Response.Success) onSuccess(data)
    return this
}

/** Runs [onError] with the failure and gives the same result on. */
suspend fun <T> Response<T>.onError(
    onError: suspend (ResponseError) -> Unit
): Response<T> {
    if (this is Response.Error) onError(errorData)
    return this
}

/** The data, or `null` for a failure the caller may ignore. */
fun <T> Response<T>.getSuccessOrNull(): T? = when (this) {
    is Response.Success -> data
    is Response.Error -> null
}

/** Short name of [getSuccessOrNull]. */
fun <T> Response<T>.getOrNull(): T? = getSuccessOrNull()

/** Wraps a ready error into a result. */
fun ResponseError.toErrorResponse(): Response.Error = Response.Error(this)

/** Handles both outcomes in one call. */
suspend fun <T> Response<T>.handleResponse(
    onSuccess: (suspend (T) -> Unit)? = null,
    onError: (suspend (ResponseError) -> Unit)? = null
) {
    when (this) {
        is Response.Success -> onSuccess?.invoke(data)
        is Response.Error -> onError?.invoke(errorData)
    }
}

/** Runs [block] and wraps its outcome. Cancellation is rethrown. */
suspend inline fun <T> responseOf(block: suspend () -> T): Response<T> = try {
    Response.Success(block())
} catch (cancellation: CancellationException) {
    throw cancellation
} catch (exception: Exception) {
    Response.Error(ResponseError(message = exception.message ?: "Unknown error"))
}

/** Joins two ready results; the first error wins. */
inline fun <A, B, R> combineResponses(
    a: Response<A>,
    b: Response<B>,
    onSuccess: (A, B) -> R
): Response<R> = when (a) {
    is Response.Error -> a
    is Response.Success -> when (b) {
        is Response.Error -> b
        is Response.Success -> Response.Success(onSuccess(a.data, b.data))
    }
}

/*
 * The `combineResponse` overloads run operations one after another, each one gets the results before it, and the first
 * error ends the chain. Overloads by the number of operations are an exception to the limits of size
 * (code/quality.md § Size and complexity).
 */

/** Chains two operations. */
suspend fun <T1, T2, R> combineResponse(
    t1: Response<T1>,
    t2: suspend (T1) -> Response<T2>,
    successTransform: suspend (T1, T2) -> R
): Response<R> = t1.flatMap { d1 ->
    t2(d1).map { d2 -> successTransform(d1, d2) }
}

/** Chains three operations. */
suspend fun <T1, T2, T3, R> combineResponse(
    t1: Response<T1>,
    t2: suspend (T1) -> Response<T2>,
    t3: suspend (T1, T2) -> Response<T3>,
    successTransform: suspend (T1, T2, T3) -> R
): Response<R> = t1.flatMap { d1 ->
    t2(d1).flatMap { d2 ->
        t3(d1, d2).map { d3 -> successTransform(d1, d2, d3) }
    }
}

/** Chains four operations. */
suspend fun <T1, T2, T3, T4, R> combineResponse(
    t1: Response<T1>,
    t2: suspend (T1) -> Response<T2>,
    t3: suspend (T1, T2) -> Response<T3>,
    t4: suspend (T1, T2, T3) -> Response<T4>,
    successTransform: suspend (T1, T2, T3, T4) -> R
): Response<R> = t1.flatMap { d1 ->
    t2(d1).flatMap { d2 ->
        t3(d1, d2).flatMap { d3 ->
            t4(d1, d2, d3).map { d4 -> successTransform(d1, d2, d3, d4) }
        }
    }
}

/** Chains five operations. */
suspend fun <T1, T2, T3, T4, T5, R> combineResponse(
    t1: Response<T1>,
    t2: suspend (T1) -> Response<T2>,
    t3: suspend (T1, T2) -> Response<T3>,
    t4: suspend (T1, T2, T3) -> Response<T4>,
    t5: suspend (T1, T2, T3, T4) -> Response<T5>,
    successTransform: suspend (T1, T2, T3, T4, T5) -> R
): Response<R> = t1.flatMap { d1 ->
    t2(d1).flatMap { d2 ->
        t3(d1, d2).flatMap { d3 ->
            t4(d1, d2, d3).flatMap { d4 ->
                t5(d1, d2, d3, d4).map { d5 -> successTransform(d1, d2, d3, d4, d5) }
            }
        }
    }
}