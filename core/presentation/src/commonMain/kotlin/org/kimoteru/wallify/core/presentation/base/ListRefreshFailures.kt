package org.kimoteru.wallify.core.presentation.base

import org.kimoteru.wallify.core.common.response.ResponseError

/** Lives in the logic, so a screen recreated after a rotation does not show the same failure again. */
internal class ListRefreshFailures {

    private val failed = mutableSetOf<Long>()

    /** A list without items is a recreated composition that has not loaded yet: its `null` [error] ends nothing. */
    fun report(listKey: Long, error: ResponseError?, hasItems: Boolean): Boolean {
        val isOver = error == null && hasItems
        if (isOver) failed.remove(listKey)

        return error != null && failed.add(listKey)
    }

    fun addRetry(retries: Set<Long>, listKey: Long): Set<Long> = if (listKey in failed) retries + listKey else retries
}