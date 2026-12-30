package org.kimoteru.wallify.core.platform.time

import android.content.Context
import android.text.format.DateFormat
import org.koin.core.annotation.Singleton

@Singleton
class AndroidClockFormat(
    private val context: Context
) : ClockFormat {
    override val is24Hour: Boolean
        get() = DateFormat.is24HourFormat(context)
}