package org.kimoteru.wallify.core.presentation.paging

/**
 * The lists with a pressed "Try again" on a failed refresh, kept for the state of a screen until they repeat
 * themselves. [withFailed] adds a list only while its failure is not over, [onChange] puts the lists into the state.
 */
class ListRetries(
    private val withFailed: (retries: Set<Long>, listKey: Long) -> Set<Long>,
    private val onChange: (retries: Set<Long>) -> Unit
) {

    /** The lists that still have to repeat themselves. */
    private var retries = emptySet<Long>()

    /** "Try again" on the failed refresh of the list [listKey]. */
    fun add(listKey: Long) = update(withFailed(retries, listKey))

    /** The list [listKey] has repeated itself. */
    fun remove(listKey: Long) = update(retries - listKey)

    /** Keeps the new set and tells the screen. */
    private fun update(retries: Set<Long>) {
        this.retries = retries
        onChange(retries)
    }
}