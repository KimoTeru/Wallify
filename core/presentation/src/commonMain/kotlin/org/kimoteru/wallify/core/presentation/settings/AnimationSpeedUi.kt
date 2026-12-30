package org.kimoteru.wallify.core.presentation.settings

import org.jetbrains.compose.resources.StringResource
import org.kimoteru.wallify.core.model.settings.AnimationSpeed
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.settings_animation_fast
import org.kimoteru.wallify.core.resources.generated.resources.settings_animation_normal
import org.kimoteru.wallify.core.resources.generated.resources.settings_animation_off
import org.kimoteru.wallify.core.resources.generated.resources.settings_animation_slow

/** Label of the speed and how many times as long as the drawn ones the transitions are. */
enum class AnimationSpeedUi(
    internal val domain: AnimationSpeed,
    val label: StringResource,
    val factor: Float
) {
    Off(AnimationSpeed.Off, Res.string.settings_animation_off, factor = 0f),
    Fast(AnimationSpeed.Fast, Res.string.settings_animation_fast, factor = 0.6f),
    Normal(AnimationSpeed.Normal, Res.string.settings_animation_normal, factor = 1f),
    Slow(AnimationSpeed.Slow, Res.string.settings_animation_slow, factor = 1.6f)
}

/** The speed as the settings keep it, for saving a choice. */
fun AnimationSpeedUi.toDomain(): AnimationSpeed = domain

/** The saved speed with its label, for the screen. */
fun AnimationSpeed.toPresentation(): AnimationSpeedUi = AnimationSpeedUi.entries.first { it.domain == this }