package org.kimoteru.wallify.core.common.response

import kotlinx.coroutines.CancellationException

/**
 * Response with a typed error [E] (for example an HTTP code or a backend error enum).
 * [ErrorMessage] carries failures that have no typed error, such as network exceptions.
 */
sealed class DetailedResponse<out T, out E> {
    /** The operation worked and gave [data]. */
    data class Success<T>(val data: T) : DetailedResponse<T, Nothing>()

    /** The operation failed with a typed [error]. */
    data class Error<E>(val error: E) : DetailedResponse<Nothing, E>()

    /** The operation failed with only a text to tell why. */
    data class ErrorMessage(val errorMessage: String) : DetailedResponse<Nothing, Nothing>()
}

/** Turns the data and the typed error into other types; a throw inside becomes [DetailedResponse.ErrorMessage]. */
suspend fun <T, R, E, F> DetailedResponse<T, E>.map(
    success: suspend (T) -> R,
    error: suspend (E) -> F
): DetailedResponse<R, F> = try {
    when (this) {
        is DetailedResponse.Success -> DetailedResponse.Success(success(data))
        is DetailedResponse.Error -> DetailedResponse.Error(error(this.error))
        is DetailedResponse.ErrorMessage -> this
    }
} catch (cancellation: CancellationException) {
    throw cancellation
} catch (exception: Exception) {
    DetailedResponse.ErrorMessage(exception.message.toString())
}

/** Turns only the data into another type, the errors pass as they are. */
suspend fun <T, R, E> DetailedResponse<T, E>.map(
    successTransform: suspend (T) -> R
): DetailedResponse<R, E> = try {
    when (this) {
        is DetailedResponse.Success -> DetailedResponse.Success(successTransform(data))
        is DetailedResponse.Error -> this
        is DetailedResponse.ErrorMessage -> this
    }
} catch (cancellation: CancellationException) {
    throw cancellation
} catch (exception: Exception) {
    DetailedResponse.ErrorMessage(exception.message.toString())
}

/** Runs [onSuccess] with the data of a success and gives the same result on. */
suspend fun <T, E> DetailedResponse<T, E>.onSuccess(
    onSuccess: suspend (T) -> Unit
): DetailedResponse<T, E> {
    if (this is DetailedResponse.Success) onSuccess(data)
    return this
}

/** Runs [onError] with a typed error and gives the same result on. */
suspend fun <T, E> DetailedResponse<T, E>.onError(
    onError: suspend (E) -> Unit
): DetailedResponse<T, E> {
    if (this is DetailedResponse.Error) onError(error)
    return this
}

/**
 * Handles every outcome in one call. A failure with only a text goes to [onErrorMessage]; without it, to [onError]
 * with [errorMessageReplacer], if there is one.
 */
suspend fun <T, E> DetailedResponse<T, E>.handleDetailedResponse(
    onSuccess: (suspend (T) -> Unit)? = null,
    onError: (suspend (E) -> Unit)? = null,
    onErrorMessage: (suspend (String) -> Unit)? = null,
    errorMessageReplacer: E? = null
) {
    when (this) {
        is DetailedResponse.Success -> onSuccess?.invoke(data)
        is DetailedResponse.Error -> onError?.invoke(error)
        is DetailedResponse.ErrorMessage -> {
            onErrorMessage?.invoke(errorMessage) ?: onError?.invoke(errorMessageReplacer ?: return)
        }
    }
}