package org.kimoteru.wallify.core.common.extensions

/** Length of a day. */
private const val MILLISECONDS_PER_DAY = 24 * 60 * 60 * 1000L

/** Whole seconds in this number of milliseconds. */
val Long.millisToSeconds: Long get() = this / 1000

/** This number of seconds in milliseconds. */
val Long.secondsToMillis: Long get() = this * 1000

/** This number of hours in seconds. */
val Long.hoursToSeconds: Long get() = this * 60 * 60

/** Number of the day since 1970 of this moment, to group by days. */
val Long.millisToEpochDay: Long get() = this / MILLISECONDS_PER_DAY

/** Formats milliseconds as `mm:ss`, or `hh:mm:ss` when the duration is an hour or longer. */
fun Long.toTimeString(): String {
    val totalSeconds = this / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60

    return if (hours > 0) {
        "${hours.twoDigits()}:${minutes.twoDigits()}:${seconds.twoDigits()}"
    } else {
        "${minutes.twoDigits()}:${seconds.twoDigits()}"
    }
}

/** Short counter: 1_234 is `1.2k`, 3_400_000 is `3.4M`; numbers below a thousand stay as they are. */
fun Long.toCompactString(): String = when {
    this >= BILLION -> toCompactString(unit = BILLION, suffix = "B")
    this >= MILLION -> toCompactString(unit = MILLION, suffix = "M")
    this >= THOUSAND -> toCompactString(unit = THOUSAND, suffix = "k")
    else -> toString()
}

/**
 * Millions with one digit after the point: megapixels of a number of pixels, megabytes of a number of bytes. Something
 * small is `0.1` and not nothing.
 */
fun Long.toMillionsString(): String {
    val tenths = (this * 10 + MILLION / 2) / MILLION
    return if (this == 0L) "0.0" else "${tenths / 10}.${tenths % 10}".takeIf { tenths > 0 } ?: "0.1"
}

/** From here a counter is written in `k`. */
private const val THOUSAND = 1_000L

/** From here a counter is written in `M`. */
private const val MILLION = 1_000_000L

/** From here a counter is written in `B`. */
private const val BILLION = 1_000_000_000L

/** The number in [unit]s with one digit after the point, cut rather than rounded. */
private fun Long.toCompactString(unit: Long, suffix: String): String {
    val tenths = this * 10 / unit
    val fraction = tenths % 10
    return if (fraction == 0L) "${tenths / 10}$suffix" else "${tenths / 10}.$fraction$suffix"
}

/** With a leading zero, as parts of a time are written. */
private fun Long.twoDigits(): String = toString().padStart(2, '0')