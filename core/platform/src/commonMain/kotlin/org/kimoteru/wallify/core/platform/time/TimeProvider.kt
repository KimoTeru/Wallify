package org.kimoteru.wallify.core.platform.time

import kotlin.time.Clock
import org.koin.core.annotation.Singleton

/** The source of "now", replaced in tests to set the moment themselves. */
interface TimeProvider {
    /** Milliseconds since the start of 1970 in UTC. */
    fun nowEpochMillis(): Long
}

/** "Now" by the clock of the device. */
@Singleton
class SystemTimeProvider : TimeProvider {
    override fun nowEpochMillis(): Long = Clock.System.now().toEpochMilliseconds()
}