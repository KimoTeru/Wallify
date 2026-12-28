package org.kimoteru.wallify.core.presentation.settings

import org.jetbrains.compose.resources.StringResource
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppMotion
import org.kimoteru.wallify.core.model.settings.AnimationSpeed
import org.kimoteru.wallify.core.model.settings.MotionSettings
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.platform.managers.system.DeviceTier
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.settings_motion_entrances
import org.kimoteru.wallify.core.resources.generated.resources.settings_motion_parallax
import org.kimoteru.wallify.core.resources.generated.resources.settings_motion_presses
import org.kimoteru.wallify.core.resources.generated.resources.settings_motion_transitions

/** One kind of motion the user may turn off: its label and its field of the settings. */
enum class MotionUi(
    val label: StringResource,
    /** Cards that come one after another and a photo that lags take a layer each while the list scrolls. */
    val isHeavy: Boolean = false,
    private val read: (MotionSettings) -> Boolean,
    private val write: (MotionSettings, Boolean) -> MotionSettings
) {
    Transitions(
        label = Res.string.settings_motion_transitions,
        read = MotionSettings::transitions,
        write = { motion, isOn -> motion.copy(transitions = isOn) }
    ),
    Entrances(
        label = Res.string.settings_motion_entrances,
        isHeavy = true,
        read = MotionSettings::entrances,
        write = { motion, isOn -> motion.copy(entrances = isOn) }
    ),
    Presses(
        label = Res.string.settings_motion_presses,
        read = MotionSettings::presses,
        write = { motion, isOn -> motion.copy(presses = isOn) }
    ),
    Parallax(
        label = Res.string.settings_motion_parallax,
        isHeavy = true,
        read = MotionSettings::parallax,
        write = { motion, isOn -> motion.copy(parallax = isOn) }
    );

    fun isOn(motion: MotionSettings): Boolean = read(motion)

    fun change(motion: MotionSettings, isOn: Boolean): MotionSettings = write(motion, isOn)
}

/** What of the motion is left to choose on a device of [tier]. */
fun motionsOn(tier: DeviceTier): List<MotionUi> =
    MotionUi.entries.filterNot { motion -> motion.isHeavy && tier == DeviceTier.Low }

/** The motion the design system draws by the saved settings; with the animations off there is none. */
fun UserSettings.toAppMotion(tier: DeviceTier): AppMotion {
    val shown = if (animationSpeed == AnimationSpeed.Off) {
        emptyList()
    } else {
        motionsOn(tier).filter { it.isOn(motion) }
    }

    return AppMotion(
        transitions = MotionUi.Transitions in shown,
        entrances = MotionUi.Entrances in shown,
        presses = MotionUi.Presses in shown,
        parallax = MotionUi.Parallax in shown
    )
}