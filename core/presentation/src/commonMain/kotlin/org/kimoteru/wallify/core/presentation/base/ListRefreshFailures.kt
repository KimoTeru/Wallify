package org.kimoteru.wallify.core.presentation.base

import org.kimoteru.wallify.core.common.response.ResponseError

/**
 * Lists whose failed refresh is already shown to the user (`RefreshErrorEffect`, `code/presentation.md` § Ошибка
 * действия). It lives in the logic, so a screen recreated after a rotation does not show the same failure again.
 */
internal class ListRefreshFailures {

    private val failed = mutableSetOf<Long>()

    /**
     * Takes the state of the list [list] and tells whether its failure is to be shown now. A list without items is a
     * recreated composition that has not loaded yet: its `null` [error] is not the end of the failure.
     */
    fun report(list: Long, error: ResponseError?, hasItems: Boolean): Boolean {
        if (error == null) {
            if (hasItems) failed.remove(list)
            return false
        }
        return failed.add(list)
    }

    /** [retries] with [list] added, if it is a failed one. */
    fun addRetry(retries: Set<Long>, list: Long): Set<Long> = if (list in failed) retries + list else retries
}