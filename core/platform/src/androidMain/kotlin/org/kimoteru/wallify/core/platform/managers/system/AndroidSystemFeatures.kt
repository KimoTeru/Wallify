package org.kimoteru.wallify.core.platform.managers.system

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.provider.Settings
import java.io.File
import org.koin.core.annotation.Singleton

private const val CPU_DIRECTORY = "/sys/devices/system/cpu"

private const val MAX_FREQUENCY_FILE = "cpufreq/cpuinfo_max_freq"

/** A phone has neither a window frame nor a menu bar. */
@Singleton
class AndroidSystemFeatures(context: Context) : SystemFeatures {

    override val hasSystemFrame: Boolean = false

    override val hasCommandKey: Boolean = false

    override val deviceTier: DeviceTier = context.deviceSpecs().tier()

    override val hasAnimations: Boolean = context.animatorScale() > 0f
}

/** "Remove animations" of the accessibility settings has no value of its own: it sets this scale to zero. */
private fun Context.animatorScale(): Float =
    Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)

private fun Context.deviceSpecs(): DeviceSpecs {
    val activityManager = getSystemService(ActivityManager::class.java)
    val cores = Runtime.getRuntime().availableProcessors()

    return DeviceSpecs(
        performanceClass = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.VERSION.MEDIA_PERFORMANCE_CLASS
        } else {
            0
        },
        isLowRam = activityManager.isLowRamDevice,
        memoryBytes = ActivityManager.MemoryInfo().also(activityManager::getMemoryInfo).totalMem,
        cores = cores,
        maxFrequencyKhz = (0 until cores).mapNotNull(::maxFrequencyKhz).maxOrNull()
    )
}

/** Some makers close the file, and then the frequency is not known. */
private fun maxFrequencyKhz(core: Int): Long? = runCatching {
    File("$CPU_DIRECTORY/cpu$core/$MAX_FREQUENCY_FILE").readText().trim().toLong()
}.getOrNull()