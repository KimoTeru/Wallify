package org.kimoteru.wallify.core.presentation.settings

import org.jetbrains.compose.resources.StringResource
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassMaterial
import org.kimoteru.wallify.core.model.settings.GlassMode
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.settings_glass_frosted
import org.kimoteru.wallify.core.resources.generated.resources.settings_glass_liquid

/** Label and material of the glass panels. */
enum class GlassModeUi(
    internal val domain: GlassMode,
    val label: StringResource,
    val material: GlassMaterial
) {
    Frosted(GlassMode.Frosted, Res.string.settings_glass_frosted, GlassMaterial.Frosted),
    Liquid(GlassMode.Liquid, Res.string.settings_glass_liquid, GlassMaterial.Liquid)
}

/** The kind of glass as the settings keep it, for saving a choice. */
fun GlassModeUi.toDomain(): GlassMode = domain

/** The saved kind of glass with its label, for the screen. */
fun GlassMode.toPresentation(): GlassModeUi = GlassModeUi.entries.first { it.domain == this }