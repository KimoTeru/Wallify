package org.kimoteru.wallify.core.presentation.settings

import org.jetbrains.compose.resources.StringResource
import org.kimoteru.wallify.core.model.settings.GraphicsMode
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.platform.managers.system.DeviceTier
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.settings_graphics_auto
import org.kimoteru.wallify.core.resources.generated.resources.settings_graphics_balanced
import org.kimoteru.wallify.core.resources.generated.resources.settings_graphics_full
import org.kimoteru.wallify.core.resources.generated.resources.settings_graphics_light

/** A `null` [tier] follows the real device. */
enum class GraphicsModeUi(
    internal val domain: GraphicsMode,
    val label: StringResource,
    internal val tier: DeviceTier?
) {
    Auto(GraphicsMode.Auto, Res.string.settings_graphics_auto, tier = null),
    Light(GraphicsMode.Light, Res.string.settings_graphics_light, DeviceTier.Low),
    Balanced(GraphicsMode.Balanced, Res.string.settings_graphics_balanced, DeviceTier.Mid),
    Full(GraphicsMode.Full, Res.string.settings_graphics_full, DeviceTier.High)
}

fun GraphicsModeUi.toDomain(): GraphicsMode = domain

fun GraphicsMode.toPresentation(): GraphicsModeUi = GraphicsModeUi.entries.first { it.domain == this }

fun DeviceTier.toGraphicsMode(): GraphicsModeUi = GraphicsModeUi.entries.first { it.tier == this }

fun UserSettings.drawnTier(device: DeviceTier): DeviceTier = graphicsMode.toPresentation().tier ?: device

/** Refraction is dearer than a blur, and a slow device has neither. */
fun UserSettings.glassModeOn(tier: DeviceTier): GlassModeUi? = when (tier) {
    DeviceTier.Low -> null
    DeviceTier.Mid -> GlassModeUi.Frosted
    DeviceTier.High -> glassMode.toPresentation()
}