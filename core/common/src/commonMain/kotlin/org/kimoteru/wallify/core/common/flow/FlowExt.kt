package org.kimoteru.wallify.core.common.flow

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** One part of each value, emitted only when that part changes. */
fun <T, R> Flow<T>.mapDistinctBy(selector: (T) -> R): Flow<R> =
    map { selector(it) }.distinctUntilChanged()

/** The same for a state: the result is a state too, with the current value from the start. */
fun <T, R> StateFlow<T>.mapDistinctBy(
    coroutineScope: CoroutineScope,
    selector: (T) -> R
): StateFlow<R> =
    map { selector(it) }
        .distinctUntilChanged()
        .stateIn(coroutineScope, SharingStarted.Eagerly, selector(value))

/** Skips the first value, which only repeats what is already known. */
fun <T> Flow<T>.dropFirst(): Flow<T> = drop(1)

/** Waits for a value that fits [predicate]; the current one counts. */
suspend fun <T> StateFlow<T>.awaitUntil(predicate: suspend (T) -> Boolean): T {
    val current = value
    return if (predicate(current)) current else filter { predicate(it) }.first()
}

/** Waits for a value that fits [predicate] in any flow. */
suspend fun <T> Flow<T>.awaitUntil(predicate: suspend (T) -> Boolean): T {
    val current = first()
    return if (predicate(current)) current else filter { predicate(it) }.first()
}