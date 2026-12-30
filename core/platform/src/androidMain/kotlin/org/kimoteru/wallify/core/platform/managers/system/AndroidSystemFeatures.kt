package org.kimoteru.wallify.core.platform.managers.system

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import java.io.File
import org.koin.core.annotation.Singleton

/** Where the kernel tells about the processor cores. */
private const val CPU_DIRECTORY = "/sys/devices/system/cpu"

/** The file of a core with its top frequency. */
private const val MAX_FREQUENCY_FILE = "cpufreq/cpuinfo_max_freq"

/** A phone has neither a window frame nor a menu bar. */
@Singleton
class AndroidSystemFeatures(context: Context) : SystemFeatures {

    override val hasSystemFrame: Boolean = false

    override val hasCommandKey: Boolean = false

    override val hasSystemSplash: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    override val deviceTier: DeviceTier = context.deviceSpecs().tier()
}

/** What the phone tells about its speed, for the [DeviceTier]. */
private fun Context.deviceSpecs(): DeviceSpecs {
    val activityManager = getSystemService(ActivityManager::class.java)
    val memory = ActivityManager.MemoryInfo().also(activityManager::getMemoryInfo)
    val cores = Runtime.getRuntime().availableProcessors()

    return DeviceSpecs(
        performanceClass = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.VERSION.MEDIA_PERFORMANCE_CLASS
        } else {
            0
        },
        isLowRam = activityManager.isLowRamDevice,
        memoryBytes = memory.totalMem,
        cores = cores,
        maxFrequencyKhz = (0 until cores).mapNotNull(::maxFrequencyKhz).maxOrNull()
    )
}

/** Some makers close the file, and then the frequency is not known. */
private fun maxFrequencyKhz(core: Int): Long? = runCatching {
    File("$CPU_DIRECTORY/cpu$core/$MAX_FREQUENCY_FILE").readText().trim().toLong()
}.getOrNull()