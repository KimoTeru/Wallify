package org.kimoteru.wallify.core.designsystem.ui.photo

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class EntranceTrackerTest {

    private fun tracker(lastIndex: Int = -1) =
        EntranceTracker(lastIndex = lastIndex, stepMillis = 40L, maxDelayMillis = 120L)

    @Test
    fun cardsOfOneFrameEnterOneAfterAnother() {
        val tracker = tracker()

        val delays = (0..2).map { index -> tracker.enter(index, nowMillis = 1_000L)?.delayMillis }

        assertEquals(listOf(0L, 40L, 80L), delays)
    }

    @Test
    fun cascadeIsCapped() {
        val tracker = tracker()

        assertEquals(120L, (0..9).map { index -> tracker.enter(index, nowMillis = 1_000L)?.delayMillis }.last())
    }

    @Test
    fun cardThatComesLaterDoesNotWait() {
        val tracker = tracker()
        tracker.enter(index = 0, nowMillis = 1_000L)

        assertEquals(0L, tracker.enter(index = 1, nowMillis = 1_300L)?.delayMillis)
    }

    @Test
    fun cardSeenBeforeDoesNotEnterAgain() {
        val tracker = tracker()
        (0..5).forEach { index -> tracker.enter(index, nowMillis = 1_000L) }

        assertNull(tracker.enter(index = 3, nowMillis = 5_000L))
    }

    @Test
    fun restoredListRemembersWhatWasSeen() {
        val tracker = tracker(lastIndex = 5)
        val inPlace = EntranceTracker.Entrance(delayMillis = 0L, isRising = false)

        assertNull(tracker.enter(index = 5, nowMillis = 1_000L))
        assertEquals(inPlace, tracker.enter(index = 6, nowMillis = 1_000L))
    }

    @Test
    fun firstCardsTakeThePlaceOfPlaceholdersAtOnce() {
        val tracker = tracker()
        tracker.placeholdersShown()

        val first = (0..2).map { index -> tracker.enter(index, nowMillis = 1_000L) }

        assertEquals(List(3) { EntranceTracker.Entrance.InPlace }, first)
        val later = EntranceTracker.Entrance(delayMillis = 0L, isRising = false)
        assertEquals(later, tracker.enter(index = 3, nowMillis = 5_000L))
    }

    @Test
    fun cardsTheUserScrollsToComeAtOnceAndDoNotRise() {
        val tracker = tracker()
        tracker.enter(index = 0, nowMillis = 1_000L)

        val scrolledTo = (1..3).map { index -> tracker.enter(index, nowMillis = 5_000L) }

        assertEquals(List(3) { EntranceTracker.Entrance(delayMillis = 0L, isRising = false) }, scrolledTo)
    }
}