package org.kimoteru.wallify.core.presentation.errors

import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.common.response.ResponseErrorType

/** Nothing is repeated by itself: a repeat is the user's choice. */
sealed interface ApiFailure<out E : ApiError> {
    data class Typed<E : ApiError>(val error: E) : ApiFailure<E>

    /** The data layer has already ended the session, nothing to show. */
    data object SessionExpired : ApiFailure<Nothing>

    /** No repeat: it would only spend the next hour's quota. */
    data object RateLimited : ApiFailure<Nothing>

    data object Retryable : ApiFailure<Nothing>
}

/**
 * The request limit goes first because the backend reports it with 403, which a screen may handle as a missing
 * permission; the typed error goes before 401 because only the sign-in declares 401, where there is no session yet.
 */
fun <E : ApiError> resolveApiFailure(
    error: ResponseError,
    typed: E?
): ApiFailure<E> = when {
    error.type == ResponseErrorType.RateLimited -> ApiFailure.RateLimited
    typed != null -> ApiFailure.Typed(typed)
    error.isUnauthorized -> ApiFailure.SessionExpired
    else -> ApiFailure.Retryable
}