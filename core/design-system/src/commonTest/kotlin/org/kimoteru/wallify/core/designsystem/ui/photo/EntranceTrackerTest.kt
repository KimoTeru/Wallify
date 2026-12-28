package org.kimoteru.wallify.core.designsystem.ui.photo

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class EntranceTrackerTest {

    private fun tracker(lastIndex: Int = -1) = EntranceTracker(lastIndex = lastIndex, stepMs = 40L, maxDelayMs = 120L)

    @Test
    fun cardsOfOneFrameEnterOneAfterAnother() {
        val tracker = tracker()

        assertEquals(listOf(0L, 40L, 80L), (0..2).map { index -> tracker.enter(index, nowMs = 1_000L)?.delayMs })
    }

    @Test
    fun cascadeIsCapped() {
        val tracker = tracker()

        assertEquals(120L, (0..9).map { index -> tracker.enter(index, nowMs = 1_000L)?.delayMs }.last())
    }

    @Test
    fun cardThatComesLaterDoesNotWait() {
        val tracker = tracker()
        tracker.enter(index = 0, nowMs = 1_000L)

        assertEquals(0L, tracker.enter(index = 1, nowMs = 1_300L)?.delayMs)
    }

    @Test
    fun cardSeenBeforeDoesNotEnterAgain() {
        val tracker = tracker()
        (0..5).forEach { index -> tracker.enter(index, nowMs = 1_000L) }

        assertNull(tracker.enter(index = 3, nowMs = 5_000L))
    }

    @Test
    fun restoredListRemembersWhatWasSeen() {
        val tracker = tracker(lastIndex = 5)

        assertNull(tracker.enter(index = 5, nowMs = 1_000L))
        assertEquals(EntranceTracker.Entrance(delayMs = 0L, isRising = false), tracker.enter(index = 6, nowMs = 1_000L))
    }

    @Test
    fun firstCardsTakeThePlaceOfPlaceholdersAtOnce() {
        val tracker = tracker()
        tracker.placeholdersShown()

        val first = (0..2).map { index -> tracker.enter(index, nowMs = 1_000L) }

        assertEquals(List(3) { EntranceTracker.Entrance.InPlace }, first)
        assertEquals(EntranceTracker.Entrance(delayMs = 0L, isRising = false), tracker.enter(index = 3, nowMs = 5_000L))
    }

    @Test
    fun cardsTheUserScrollsToComeAtOnceAndDoNotRise() {
        val tracker = tracker()
        tracker.enter(index = 0, nowMs = 1_000L)

        val scrolledTo = (1..3).map { index -> tracker.enter(index, nowMs = 5_000L) }

        assertEquals(List(3) { EntranceTracker.Entrance(delayMs = 0L, isRising = false) }, scrolledTo)
    }
}