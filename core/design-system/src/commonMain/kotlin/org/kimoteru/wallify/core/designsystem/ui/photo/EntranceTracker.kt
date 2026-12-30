package org.kimoteru.wallify.core.designsystem.ui.photo

/** The list has just been opened while its cards come within this time after the first one. */
private const val FIRST_SHOW_MILLIS = 600L

/**
 * Order in which the cards of a list enter the screen. Cards that come in one frame follow each other by [stepMillis],
 * not later than [maxDelayMillis] after the first; a card seen before does not enter again when the list is scrolled
 * back. Cards the user scrolls to come at once and do not rise: on the go it would look like a jump. The first cards
 * that take the place of placeholders do not enter at all: an empty place between the two is a blink. Plain numbers, no
 * Compose. [lastIndex] is the last card seen, kept over a rotation.
 */
internal class EntranceTracker(
    lastIndex: Int,
    private val stepMillis: Long,
    private val maxDelayMillis: Long
) {
    /** The furthest card seen; saved, so a rotation does not play the entrance again. */
    var lastIndex: Int = lastIndex
        private set

    /** When the first card came; a list restored after a rotation was shown before. */
    private var firstShownAt: Long? = if (lastIndex >= 0) Long.MIN_VALUE / 2 else null

    /** When the next card of the cascade may start. */
    private var nextStartAt = 0L

    /** Placeholders stand where the cards will be. */
    private var hasPlaceholders = false

    /** The list shows placeholders: the cards that take their places will not enter. */
    fun placeholdersShown() {
        hasPlaceholders = true
    }

    /** How the card at [index] enters; `null` when it was seen before. */
    fun enter(index: Int, nowMillis: Long): Entrance? {
        val isNew = index > lastIndex

        return if (isNew) enterNew(index, nowMillis) else null
    }

    /** How a card that was not seen yet enters; it counts as seen from now on. */
    private fun enterNew(index: Int, nowMillis: Long): Entrance {
        lastIndex = index

        val firstAt = firstShownAt ?: nowMillis.also { firstShownAt = it }

        return when {
            nowMillis - firstAt > FIRST_SHOW_MILLIS -> Entrance(delayMillis = 0L, isRising = false)
            hasPlaceholders -> Entrance.InPlace
            else -> nextInCascade(nowMillis)
        }
    }

    /** The next step of the cascade of the first show. */
    private fun nextInCascade(nowMillis: Long): Entrance {
        val delayMillis = (nextStartAt - nowMillis).coerceIn(0L, maxDelayMillis)
        nextStartAt = nowMillis + delayMillis + stepMillis

        return Entrance(delayMillis = delayMillis, isRising = true)
    }

    /** How one card comes in; [delayMillis] is `null` for a card that is shown at once. */
    data class Entrance(val delayMillis: Long?, val isRising: Boolean) {
        /** The entrances that are always the same. */
        companion object {
            /** A card that is simply there. */
            val InPlace = Entrance(delayMillis = null, isRising = false)
        }
    }
}