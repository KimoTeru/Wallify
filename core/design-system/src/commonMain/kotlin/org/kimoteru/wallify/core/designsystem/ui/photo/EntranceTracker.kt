package org.kimoteru.wallify.core.designsystem.ui.photo

private const val FIRST_SHOW_MILLIS = 600L

/**
 * Cards the user scrolls to do not rise: on the go it would look like a jump. The first cards that take the place of
 * placeholders do not enter at all: an empty place between the two is a blink.
 */
internal class EntranceTracker(
    lastIndex: Int,
    private val stepMillis: Long,
    private val maxDelayMillis: Long
) {
    var lastIndex: Int = lastIndex
        private set

    /** A list restored after a rotation was shown before. */
    private var firstShownAt: Long? = if (lastIndex >= 0) Long.MIN_VALUE / 2 else null

    private var nextStartAt = 0L

    private var hasPlaceholders = false

    fun placeholdersShown() {
        hasPlaceholders = true
    }

    /** `null` when the card was seen before. */
    fun enter(index: Int, nowMillis: Long): Entrance? {
        val isNew = index > lastIndex

        return if (isNew) enterNew(index, nowMillis) else null
    }

    private fun enterNew(index: Int, nowMillis: Long): Entrance {
        lastIndex = index

        val firstAt = firstShownAt ?: nowMillis.also { firstShownAt = it }

        return when {
            nowMillis - firstAt > FIRST_SHOW_MILLIS -> Entrance(delayMillis = 0L, isRising = false)
            hasPlaceholders -> Entrance.InPlace
            else -> nextInCascade(nowMillis)
        }
    }

    private fun nextInCascade(nowMillis: Long): Entrance {
        val delayMillis = (nextStartAt - nowMillis).coerceIn(0L, maxDelayMillis)
        nextStartAt = nowMillis + delayMillis + stepMillis

        return Entrance(delayMillis = delayMillis, isRising = true)
    }

    /** [delayMillis] is `null` for a card that is shown at once. */
    data class Entrance(val delayMillis: Long?, val isRising: Boolean) {
        companion object {
            val InPlace = Entrance(delayMillis = null, isRising = false)
        }
    }
}