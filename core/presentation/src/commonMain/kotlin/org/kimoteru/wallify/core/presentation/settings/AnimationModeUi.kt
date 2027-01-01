package org.kimoteru.wallify.core.presentation.settings

import org.jetbrains.compose.resources.StringResource
import org.kimoteru.wallify.core.model.settings.AnimationMode
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.platform.managers.system.DeviceTier
import org.kimoteru.wallify.core.platform.managers.system.SystemFeatures
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.settings_animation_off
import org.kimoteru.wallify.core.resources.generated.resources.settings_animation_on

/** [factor]: how many times as long as the drawn ones the transitions are. */
enum class AnimationModeUi(
    internal val domain: AnimationMode,
    val label: StringResource,
    val factor: Float
) {
    Off(AnimationMode.Off, Res.string.settings_animation_off, factor = 0f),
    On(AnimationMode.On, Res.string.settings_animation_on, factor = 0.6f)
}

fun AnimationModeUi.toDomain(): AnimationMode = domain

fun AnimationMode.toPresentation(): AnimationModeUi = AnimationModeUi.entries.first { it.domain == this }

/** Until the user chooses, there are no animations on a slow device and where the system has removed them. */
fun UserSettings.animationModeOn(system: SystemFeatures): AnimationModeUi {
    val canAnimate = system.hasAnimations && system.deviceTier != DeviceTier.Low
    val systemMode = if (canAnimate) AnimationModeUi.On else AnimationModeUi.Off

    return animationMode?.toPresentation() ?: systemMode
}