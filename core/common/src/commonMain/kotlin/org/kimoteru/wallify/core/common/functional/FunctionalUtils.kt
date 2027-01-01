package org.kimoteru.wallify.core.common.functional

inline fun <T> runIfOrNull(condition: Boolean, block: () -> T): T? = if (condition) block() else null