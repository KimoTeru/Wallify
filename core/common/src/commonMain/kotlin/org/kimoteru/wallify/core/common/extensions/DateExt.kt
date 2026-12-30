package org.kimoteru.wallify.core.common.extensions

private val isoYearPrefix = Regex("""^(\d{4})-\d{2}-\d{2}""")

fun String.toYear(): Int? = isoYearPrefix.find(trim())?.groupValues?.get(1)?.toIntOrNull()