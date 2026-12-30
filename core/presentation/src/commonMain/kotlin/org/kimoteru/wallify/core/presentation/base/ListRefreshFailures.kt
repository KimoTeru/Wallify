package org.kimoteru.wallify.core.presentation.base

import org.kimoteru.wallify.core.common.response.ResponseError

/**
 * Lists whose failed refresh is already shown to the user (`RefreshErrorEffect`, `code/presentation.md` § Action
 * failure). It lives in the logic, so a screen recreated after a rotation does not show the same failure again.
 */
internal class ListRefreshFailures {

    /** The lists whose failure is shown and not over yet. */
    private val failed = mutableSetOf<Long>()

    /**
     * Takes the state of the list [listKey] and tells whether its failure is to be shown now. A list without items is a
     * recreated composition that has not loaded yet: its `null` [error] is not the end of the failure.
     */
    fun report(listKey: Long, error: ResponseError?, hasItems: Boolean): Boolean {
        val isOver = error == null && hasItems
        if (isOver) failed.remove(listKey)

        return error != null && failed.add(listKey)
    }

    /** [retries] with [listKey] added, if it is a failed one. */
    fun addRetry(retries: Set<Long>, listKey: Long): Set<Long> = if (listKey in failed) retries + listKey else retries
}