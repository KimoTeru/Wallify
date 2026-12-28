package org.kimoteru.wallify.core.designsystem.ui.photo

/** The list has just been opened while its cards come within this time after the first one. */
private const val FIRST_SHOW_MS = 600L

/**
 * Order in which the cards of a list enter the screen. Cards that come in one frame follow each other by [stepMs], not
 * later than [maxDelayMs] after the first; a card seen before does not enter again when the list is scrolled back.
 * Cards the user scrolls to come at once and do not rise: on the go it would look like a jump. The first cards that
 * take the place of placeholders do not enter at all: an empty place between the two is a blink. Plain numbers, no
 * Compose. [lastIndex] is the last card seen, kept over a rotation.
 */
internal class EntranceTracker(
    lastIndex: Int,
    private val stepMs: Long,
    private val maxDelayMs: Long
) {
    var lastIndex: Int = lastIndex
        private set

    /** When the first card came; a list restored after a rotation was shown before. */
    private var firstShownMs: Long? = if (lastIndex >= 0) Long.MIN_VALUE / 2 else null
    private var nextStartMs = 0L

    /** Placeholders stand where the cards will be. */
    private var hasPlaceholders = false

    fun placeholdersShown() {
        hasPlaceholders = true
    }

    /** How the card at [index] enters; `null` when it was seen before. */
    fun enter(index: Int, nowMs: Long): Entrance? {
        if (index <= lastIndex) return null
        lastIndex = index

        val firstMs = firstShownMs ?: nowMs.also { firstShownMs = it }
        if (nowMs - firstMs > FIRST_SHOW_MS) return Entrance(delayMs = 0L, isRising = false)

        if (hasPlaceholders) return Entrance.InPlace

        val delayMs = (nextStartMs - nowMs).coerceIn(0L, maxDelayMs)
        nextStartMs = nowMs + delayMs + stepMs

        return Entrance(delayMs = delayMs, isRising = true)
    }

    /** [delayMs] is `null` for a card that is shown at once. */
    data class Entrance(val delayMs: Long?, val isRising: Boolean) {
        companion object {
            val InPlace = Entrance(delayMs = null, isRising = false)
        }
    }
}