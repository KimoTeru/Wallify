package org.kimoteru.wallify.core.designsystem.ui.haptic

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf

/** [force] is 0…1 of the strongest one. */
@Immutable
data class HapticPulse(
    val pauseMillis: Long = 0L,
    val lengthMillis: Long,
    val force: Float
)

enum class Haptic(vararg pulses: HapticPulse) {
    Press(HapticPulse(lengthMillis = 12L, force = 0.35f)),
    Choice(HapticPulse(lengthMillis = 10L, force = 0.5f)),
    Threshold(HapticPulse(lengthMillis = 20L, force = 0.8f)),
    Success(
        HapticPulse(lengthMillis = 14L, force = 0.5f),
        HapticPulse(pauseMillis = 80L, lengthMillis = 28L, force = 1f)
    ),
    Failure(
        HapticPulse(lengthMillis = 22L, force = 0.9f),
        HapticPulse(pauseMillis = 60L, lengthMillis = 22L, force = 0.9f),
        HapticPulse(pauseMillis = 60L, lengthMillis = 36L, force = 1f)
    );

    val pulses: List<HapticPulse> = pulses.toList()
}

/** [strength] is 0…1, zero is silence. */
@Immutable
data class HapticLook(
    val strength: Float = 0.7f,
    val isEnabledPresses: Boolean = true,
    val isEnabledChoices: Boolean = true,
    val isEnabledGestures: Boolean = true,
    val isEnabledResults: Boolean = true
)

fun interface HapticPlayer {
    fun play(haptic: Haptic, strength: Float)
}

/** A device without a motor ([player] is `null`) is silent. */
@Stable
class AppHaptics(
    private val player: HapticPlayer?,
    private val look: HapticLook
) {
    /** There is something to set up: a computer has no motor. */
    val isAvailable: Boolean = player != null

    fun play(haptic: Haptic) {
        val isOn = when (haptic) {
            Haptic.Press -> look.isEnabledPresses
            Haptic.Choice -> look.isEnabledChoices
            Haptic.Threshold -> look.isEnabledGestures
            Haptic.Success, Haptic.Failure -> look.isEnabledResults
        }

        if (isOn) preview(haptic = haptic, strength = look.strength)
    }

    /** Lets the user feel a choice at once, before it is saved. */
    fun preview(haptic: Haptic, strength: Float = look.strength) {
        if (strength > 0f) player?.play(haptic, strength)
    }
}

/** A local, for a press to be felt without passing it down; silent until the theme sets it. */
val LocalHaptics = staticCompositionLocalOf { AppHaptics(player = null, look = HapticLook()) }

/** `null` where there is no motor. */
@Composable
internal expect fun rememberHapticPlayer(): HapticPlayer?