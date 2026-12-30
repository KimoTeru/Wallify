package org.kimoteru.wallify.core.designsystem.ui.haptic

import android.Manifest
import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.annotation.RequiresPermission
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlin.math.roundToInt

/** The strongest amplitude Android takes. */
private const val MAX_AMPLITUDE = 255

/** The player over the motor of the phone, `null` if it has none. */
@Composable
internal actual fun rememberHapticPlayer(): HapticPlayer? {
    val context = LocalContext.current.applicationContext

    return remember(context) {
        context.vibrator()
            ?.takeIf { it.hasVibrator() }
            ?.let { vibrator -> HapticPlayer { haptic, strength -> vibrator.play(haptic, strength) } }
    }
}

/** The motor of the phone, asked for the way the version of Android wants. */
private fun Context.vibrator(): Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    getSystemService(VibratorManager::class.java)?.defaultVibrator
} else {
    @Suppress("DEPRECATION")
    getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
}

/**
 * The vibration is marked as an answer to a touch, so the system setting of touch vibration silences it too. A motor
 * that knows only one force gets the strength as the length of the push.
 */
@RequiresPermission(Manifest.permission.VIBRATE)
private fun Vibrator.play(haptic: Haptic, strength: Float) {
    val hasForce = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && hasAmplitudeControl()
    val timings = haptic.pulses.flatMap { pulse ->
        val length = if (hasForce) pulse.lengthMillis else (pulse.lengthMillis * (1f + strength)).toLong()

        listOf(pulse.pauseMillis, length)
    }.toLongArray()

    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
        @Suppress("DEPRECATION")
        vibrate(timings, -1, touchAudioAttributes())
        return
    }

    val effect = if (hasForce) {
        val amplitudes = haptic.pulses.flatMap { pulse ->
            listOf(0, (pulse.force * strength * MAX_AMPLITUDE).roundToInt().coerceIn(1, MAX_AMPLITUDE))
        }.toIntArray()

        VibrationEffect.createWaveform(timings, amplitudes, -1)
    } else {
        VibrationEffect.createWaveform(timings, -1)
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH))
    } else {
        @Suppress("DEPRECATION")
        vibrate(effect, touchAudioAttributes())
    }
}

/** Marks a vibration as a response to touch, so the settings of the phone apply to it. */
private fun touchAudioAttributes(): AudioAttributes = AudioAttributes.Builder()
    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
    .build()