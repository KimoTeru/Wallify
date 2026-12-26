package org.kimoteru.wallify.core.platform.time

import kotlin.test.Test
import kotlin.test.assertEquals

class DeviceClockTest {

    private var now = 0L
    private var offset = 0L

    private val clock = DeviceClock(
        time = object : TimeProvider {
            override fun nowEpochMillis() = now
        },
        timeZone = object : TimeZoneProvider {
            override fun offsetMillis(epochMillis: Long) = offset
        },
        format = object : ClockFormat {
            override val is24Hour = true
        }
    )

    @Test
    fun startOfTheEpochIsAThursday() {
        assertEquals(deviceTime(hour = 0, minute = 0, weekday = 3, day = 1, month = 1), clock.now())
    }

    /** 26 December 2026, 20:41 in Bishkek, is 14:41 in UTC. */
    @Test
    fun timeIsLocal() {
        now = 1_798_296_060_000L
        offset = 6 * 3_600_000L

        assertEquals(deviceTime(hour = 20, minute = 41, weekday = 5, day = 26, month = 12), clock.now())
    }

    @Test
    fun zoneMovesTheDayToo() {
        offset = -3_600_000L

        assertEquals(deviceTime(hour = 23, minute = 0, weekday = 2, day = 31, month = 12), clock.now())
    }

    @Test
    fun leapDayIsKnown() {
        now = 1_709_164_800_000L

        assertEquals(29 to 2, clock.now().run { day to month })
    }

    private fun deviceTime(hour: Int, minute: Int, weekday: Int, day: Int, month: Int) =
        DeviceTime(hour = hour, minute = minute, weekday = weekday, day = day, month = month, is24Hour = true)
}