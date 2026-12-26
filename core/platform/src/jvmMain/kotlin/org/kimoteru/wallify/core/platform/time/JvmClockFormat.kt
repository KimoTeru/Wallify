package org.kimoteru.wallify.core.platform.time

import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Locale
import org.koin.core.annotation.Singleton

/** Java knows the region of the system, not its own switch of the hours. */
@Singleton
class JvmClockFormat : ClockFormat {
    override val is24Hour: Boolean
        get() {
            val format = DateFormat.getTimeInstance(DateFormat.SHORT, Locale.getDefault(Locale.Category.FORMAT))

            return (format as? SimpleDateFormat)?.toPattern()?.contains('H') ?: true
        }
}