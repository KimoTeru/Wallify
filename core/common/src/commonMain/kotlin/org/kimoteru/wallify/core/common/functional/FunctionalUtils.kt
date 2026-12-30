package org.kimoteru.wallify.core.common.functional

/** The result of [block] when [condition] holds, otherwise `null`: an `if` without `else` as a value. */
inline fun <T> runIfOrNull(condition: Boolean, block: () -> T): T? {
    return if (condition) block() else null
}