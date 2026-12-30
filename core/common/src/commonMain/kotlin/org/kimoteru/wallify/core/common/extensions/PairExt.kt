package org.kimoteru.wallify.core.common.extensions

/** The smaller of the two numbers, such as the shorter side of a size. */
fun Pair<Int, Int>.min(): Int = minOf(first, second)

/** The greater of the two numbers, such as the longer side of a size. */
fun Pair<Int, Int>.max(): Int = maxOf(first, second)