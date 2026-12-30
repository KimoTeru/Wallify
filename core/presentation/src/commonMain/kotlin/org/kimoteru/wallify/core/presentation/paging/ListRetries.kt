package org.kimoteru.wallify.core.presentation.paging

/** A pressed "Try again" does not reach the list itself: it waits in the state of the screen until the list repeats. */
class ListRetries(
    private val withFailed: (retries: Set<Long>, listKey: Long) -> Set<Long>,
    private val onChange: (retries: Set<Long>) -> Unit
) {

    private var retries = emptySet<Long>()

    fun add(listKey: Long) = update(withFailed(retries, listKey))

    fun remove(listKey: Long) = update(retries - listKey)

    private fun update(retries: Set<Long>) {
        this.retries = retries
        onChange(retries)
    }
}