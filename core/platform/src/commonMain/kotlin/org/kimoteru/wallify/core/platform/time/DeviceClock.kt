package org.kimoteru.wallify.core.platform.time

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.koin.core.annotation.Singleton

private const val MINUTE_MILLIS = 60_000L
private const val DAY_MILLIS = 86_400_000L
private const val MINUTES_OF_HOUR = 60
private const val DAYS_OF_WEEK = 7

/** The first of January 1970 was a Thursday, the fourth day of a week that starts on Monday. */
private const val FIRST_WEEKDAY = 3

/** The calendar repeats every 400 years; they are counted from the first of March 0000, so a leap day is the last. */
private const val DAYS_TO_EPOCH = 719_468
private const val DAYS_OF_ERA = 146_097
private const val DAYS_OF_FOUR_YEARS = 1_460
private const val DAYS_OF_CENTURY = 36_524
private const val DAYS_OF_YEAR = 365
private const val DAYS_OF_FIVE_MONTHS = 153

/** How the clock of the device shows the time: the user chooses 12 or 24 hours in the system settings. */
interface ClockFormat {
    val is24Hour: Boolean
}

/** What the clock and the calendar of the device show. [weekday] is 0…6 from Monday, [month] is 1…12. */
data class DeviceTime(
    val hour: Int,
    val minute: Int,
    val weekday: Int,
    val day: Int,
    val month: Int,
    val is24Hour: Boolean
)

@Singleton
class DeviceClock(
    private val time: TimeProvider,
    private val timeZone: TimeZoneProvider,
    private val format: ClockFormat
) {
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

    private fun localMillis(): Long = time.nowEpochMillis().let { now -> now + timeZone.offsetMillis(now) }
}

/** There is no date library in the project (`code/code-style.md` § Время). */
private fun monthAndDay(epochDay: Int): Pair<Int, Int> {
    val dayOfEra = (epochDay + DAYS_TO_EPOCH).mod(DAYS_OF_ERA)
    val yearOfEra = (
        dayOfEra - dayOfEra / DAYS_OF_FOUR_YEARS + dayOfEra / DAYS_OF_CENTURY - dayOfEra / (DAYS_OF_ERA - 1)
        ) / DAYS_OF_YEAR
    val dayOfYear = dayOfEra - (DAYS_OF_YEAR * yearOfEra + yearOfEra / 4 - yearOfEra / 100)
    val monthFromMarch = (5 * dayOfYear + 2) / DAYS_OF_FIVE_MONTHS

    return (monthFromMarch + 2) % 12 + 1 to dayOfYear - (DAYS_OF_FIVE_MONTHS * monthFromMarch + 2) / 5 + 1
}