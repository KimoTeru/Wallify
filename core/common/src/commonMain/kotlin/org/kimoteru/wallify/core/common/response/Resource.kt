package org.kimoteru.wallify.core.common.response

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.transform

/** Loading state wrapper for UI: loading, data or error. */
sealed interface Resource<out T> {
    /** Nothing to show yet. */
    data object Loading : Resource<Nothing>

    /** There is [data] to show. */
    data class Success<T>(val data: T) : Resource<T>

    /** Nothing to show, [error] says why. */
    data class Error(val error: ResponseError) : Resource<Nothing>
}

/** The result of an operation as a state of a screen. */
fun <T> Response<T>.asResource(): Resource<T> = when (this) {
    is Response.Success -> Resource.Success(data)
    is Response.Error -> Resource.Error(errorData)
}

/** Emits [Resource.Loading], then each value as [Resource.Success]. Failures become [Resource.Error]. */
fun <T> Flow<T>.asResource(): Flow<Resource<T>> = map<T, Resource<T>> { value -> Resource.Success(value) }
    .onStart { emit(Resource.Loading) }
    .catch { throwable ->
        if (throwable is CancellationException) throw throwable
        emit(Resource.Error(ResponseError(message = throwable.message ?: "Unknown error")))
    }

/** Only the data of [Resource.Success]: for an extra of a screen that shows neither its loading nor its failure. */
fun <T> Flow<Resource<T>>.successData(): Flow<T> = transform { resource ->
    if (resource is Resource.Success) emit(resource.data)
}

/** A flow of results as states of a screen, with [Resource.Loading] before the first one. */
fun <T> Flow<Response<T>>.asResourceFlow(): Flow<Resource<T>> = map { response -> response.asResource() }
    .onStart { emit(Resource.Loading) }