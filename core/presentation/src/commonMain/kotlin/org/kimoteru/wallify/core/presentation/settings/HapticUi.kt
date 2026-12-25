package org.kimoteru.wallify.core.presentation.settings

import org.jetbrains.compose.resources.StringResource
import org.kimoteru.wallify.core.designsystem.ui.haptic.Haptic
import org.kimoteru.wallify.core.designsystem.ui.haptic.HapticLook
import org.kimoteru.wallify.core.model.settings.HapticSettings
import org.kimoteru.wallify.core.model.settings.HapticStrength
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.settings_haptic_choices
import org.kimoteru.wallify.core.resources.generated.resources.settings_haptic_gestures
import org.kimoteru.wallify.core.resources.generated.resources.settings_haptic_light
import org.kimoteru.wallify.core.resources.generated.resources.settings_haptic_normal
import org.kimoteru.wallify.core.resources.generated.resources.settings_haptic_off
import org.kimoteru.wallify.core.resources.generated.resources.settings_haptic_presses
import org.kimoteru.wallify.core.resources.generated.resources.settings_haptic_results
import org.kimoteru.wallify.core.resources.generated.resources.settings_haptic_strong

/** Label of the strength and its share of the full force of the motor. */
enum class HapticStrengthUi(
    internal val domain: HapticStrength,
    val label: StringResource,
    val factor: Float
) {
    Off(HapticStrength.Off, Res.string.settings_haptic_off, factor = 0f),
    Light(HapticStrength.Light, Res.string.settings_haptic_light, factor = 0.4f),
    Normal(HapticStrength.Normal, Res.string.settings_haptic_normal, factor = 0.7f),
    Strong(HapticStrength.Strong, Res.string.settings_haptic_strong, factor = 1f)
}

fun HapticStrengthUi.toDomain(): HapticStrength = domain

fun HapticStrength.toPresentation(): HapticStrengthUi = HapticStrengthUi.entries.first { it.domain == this }

/** One kind of vibration the user may turn off: its label, what it feels like and its field of the settings. */
enum class HapticKindUi(
    val label: StringResource,
    val sample: Haptic,
    private val read: (HapticSettings) -> Boolean,
    private val write: (HapticSettings, Boolean) -> HapticSettings
) {
    Presses(
        label = Res.string.settings_haptic_presses,
        sample = Haptic.Press,
        read = HapticSettings::presses,
        write = { haptics, isOn -> haptics.copy(presses = isOn) }
    ),
    Choices(
        label = Res.string.settings_haptic_choices,
        sample = Haptic.Choice,
        read = HapticSettings::choices,
        write = { haptics, isOn -> haptics.copy(choices = isOn) }
    ),
    Gestures(
        label = Res.string.settings_haptic_gestures,
        sample = Haptic.Threshold,
        read = HapticSettings::gestures,
        write = { haptics, isOn -> haptics.copy(gestures = isOn) }
    ),
    Results(
        label = Res.string.settings_haptic_results,
        sample = Haptic.Success,
        read = HapticSettings::results,
        write = { haptics, isOn -> haptics.copy(results = isOn) }
    );

    fun isOn(haptics: HapticSettings): Boolean = read(haptics)

    fun change(haptics: HapticSettings, isOn: Boolean): HapticSettings = write(haptics, isOn)
}

/** The vibration the design system plays by the saved settings. */
fun HapticSettings.toHapticLook(): HapticLook = HapticLook(
    strength = strength.toPresentation().factor,
    presses = presses,
    choices = choices,
    gestures = gestures,
    results = results
)