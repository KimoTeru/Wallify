package org.kimoteru.wallify.core.platform.time

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.koin.core.annotation.Singleton

/** Length of a minute, the step the clock of the screen is updated by. */
private const val MINUTE_MILLIS = 60_000L

/** Length of a day, to split the local time into the date and the time of day. */
private const val DAY_MILLIS = 86_400_000L

/** Splits the minutes of a day into hours and minutes. */
private const val MINUTES_OF_HOUR = 60

/** Length of a week, to count the day of the week. */
private const val DAYS_OF_WEEK = 7

/** The first of January 1970 was a Thursday, the fourth day of a week that starts on Monday. */
private const val FIRST_WEEKDAY = 3

/** The calendar repeats every 400 years; they are counted from the first of March 0000, so a leap day is the last. */
private const val DAYS_TO_EPOCH = 719_468

/** Days in the 400 years after which the calendar repeats. */
private const val DAYS_OF_ERA = 146_097

/** Days of four years without their leap day, to find the leap years inside an era. */
private const val DAYS_OF_FOUR_YEARS = 1_460

/** Days of a century, which skips one leap day. */
private const val DAYS_OF_CENTURY = 36_524

/** Days of a year that is not a leap one. */
private const val DAYS_OF_YEAR = 365

/** Days of the five months from March: the lengths of the months repeat with this period. */
private const val DAYS_OF_FIVE_MONTHS = 153

/** How the clock of the device shows the time: the user chooses 12 or 24 hours in the system settings. */
interface ClockFormat {
    /** Whether hours go up to 23, without AM and PM. */
    val is24Hour: Boolean
}

/** What the clock and the calendar of the device show. [weekday] is 0…6 from Monday, [month] is 1…12. */
data class DeviceTime(
    /** Hour of the day, 0…23. */
    val hour: Int,
    /** Minute of the hour. */
    val minute: Int,
    /** Day of the week, 0 is Monday. */
    val weekday: Int,
    /** Day of the month, from 1. */
    val day: Int,
    /** Month of the year, from 1. */
    val month: Int,
    /** Whether the hour is shown without AM and PM. */
    val is24Hour: Boolean
)

/** The local time and date of the device for the clock and the "today" of a screen. */
@Singleton
class DeviceClock(
    private val time: TimeProvider,
    private val timeZone: TimeZoneProvider,
    private val format: ClockFormat
) {
    /** The time and date of this moment in the time zone of the device. */
    fun now(): DeviceTime {
        val millis = localMillis()
        val minutes = (millis.mod(DAY_MILLIS) / MINUTE_MILLIS).toInt()
        val epochDay = millis.floorDiv(DAY_MILLIS).toInt()
        val (month, day) = monthAndDay(epochDay)

        return DeviceTime(
            hour = minutes / MINUTES_OF_HOUR,
            minute = minutes % MINUTES_OF_HOUR,
            weekday = (epochDay + FIRST_WEEKDAY).mod(DAYS_OF_WEEK),
            day = day,
            month = month,
            is24Hour = format.is24Hour
        )
    }

    /** The time now and then at the start of every minute. */
    fun minutes(): Flow<DeviceTime> = flow {
        while (true) {
            emit(now())
            delay(MINUTE_MILLIS - localMillis().mod(MINUTE_MILLIS))
        }
    }

    /** "Now" moved by the zone offset, so that dividing it gives the local date and time. */
    private fun localMillis(): Long = time.nowEpochMillis().let { now -> now + timeZone.offsetMillis(now) }
}

/** There is no date library in the project (`code/code-style.md` § Time). */
private fun monthAndDay(epochDay: Int): Pair<Int, Int> {
    val dayOfEra = (epochDay + DAYS_TO_EPOCH).mod(DAYS_OF_ERA)
    val yearOfEra = (
        dayOfEra - dayOfEra / DAYS_OF_FOUR_YEARS + dayOfEra / DAYS_OF_CENTURY - dayOfEra / (DAYS_OF_ERA - 1)
        ) / DAYS_OF_YEAR
    val dayOfYear = dayOfEra - (DAYS_OF_YEAR * yearOfEra + yearOfEra / 4 - yearOfEra / 100)
    val monthFromMarch = (5 * dayOfYear + 2) / DAYS_OF_FIVE_MONTHS

    return (monthFromMarch + 2) % 12 + 1 to dayOfYear - (DAYS_OF_FIVE_MONTHS * monthFromMarch + 2) / 5 + 1
}