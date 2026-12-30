package org.kimoteru.wallify.core.platform.managers.system

/** Bytes in a gibibyte, the unit the memory limits below are written in. */
private const val GIB = 1024L * 1024L * 1024L

/** A phone sold as one with 4 GB reports less: a part is taken by the system before it counts the memory. */
private const val LOW_MEMORY = 4 * GIB

/** The memory a fast device has at least: what a phone sold with 8 GB reports. */
private const val HIGH_MEMORY = 7 * GIB

/** With so many cores or fewer a device is slow. */
private const val FEW_CORES = 4

/** A fast device has at least so many cores. */
private const val MANY_CORES = 8

/** A device whose fastest core is below this frequency is slow. */
private const val SLOW_CORE_KHZ = 2_100_000L

/** The fastest core of a fast device reaches at least this frequency. */
private const val FAST_CORE_KHZ = 2_800_000L

/** Android 12: the first version whose requirements define a class of fast devices. */
private const val FIRST_PERFORMANCE_CLASS = 31

/** How much drawing the device does in time for its screen. */
enum class DeviceTier { Low, Mid, High }

/** What a phone tells about itself; `null` for what it hides. */
data class DeviceSpecs(
    /** The class the maker has proved by the tests of Android, 0 without one. */
    val performanceClass: Int,
    /** Whether the system itself calls the device short of memory. */
    val isLowRam: Boolean,
    /** All the memory the system counts. */
    val memoryBytes: Long,
    /** The number of processor cores. */
    val cores: Int,
    /** The top frequency of the fastest core. */
    val maxFrequencyKhz: Long?
)

/**
 * The class of Android is trusted first. Most fast phones are not certified though, so the rest are told apart by
 * the memory and the processor: one weak part is enough for a slow device, a fast one has none.
 */
fun DeviceSpecs.tier(): DeviceTier = when {
    isLowRam -> DeviceTier.Low
    performanceClass >= FIRST_PERFORMANCE_CLASS -> DeviceTier.High
    memoryBytes < LOW_MEMORY || cores <= FEW_CORES -> DeviceTier.Low
    maxFrequencyKhz != null && maxFrequencyKhz < SLOW_CORE_KHZ -> DeviceTier.Low
    memoryBytes >= HIGH_MEMORY && cores >= MANY_CORES && (maxFrequencyKhz ?: 0L) >= FAST_CORE_KHZ -> DeviceTier.High
    else -> DeviceTier.Mid
}