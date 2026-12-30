package org.kimoteru.wallify.core.presentation.settings

import org.jetbrains.compose.resources.StringResource
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLook
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassMaterial
import org.kimoteru.wallify.core.model.settings.GlassSettings
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.platform.managers.system.DeviceTier
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.settings_glass_blur
import org.kimoteru.wallify.core.resources.generated.resources.settings_glass_highlight
import org.kimoteru.wallify.core.resources.generated.resources.settings_glass_refraction
import org.kimoteru.wallify.core.resources.generated.resources.settings_glass_transparency

/** The settings keep a strength in percents, the design system takes a share of one. */
private const val PERCENTS = 100f

enum class GlassParameterUi(
    val label: StringResource,
    val modes: List<GlassModeUi> = GlassModeUi.entries,
    private val read: (GlassSettings) -> Int,
    private val write: (GlassSettings, Int) -> GlassSettings
) {
    Transparency(
        label = Res.string.settings_glass_transparency,
        read = GlassSettings::transparency,
        write = { glass, percent -> glass.copy(transparency = percent) }
    ),
    Blur(
        label = Res.string.settings_glass_blur,
        read = GlassSettings::blur,
        write = { glass, percent -> glass.copy(blur = percent) }
    ),
    Refraction(
        label = Res.string.settings_glass_refraction,
        modes = listOf(GlassModeUi.Liquid),
        read = GlassSettings::refraction,
        write = { glass, percent -> glass.copy(refraction = percent) }
    ),
    Highlight(
        label = Res.string.settings_glass_highlight,
        modes = listOf(GlassModeUi.Liquid),
        read = GlassSettings::highlight,
        write = { glass, percent -> glass.copy(highlight = percent) }
    );

    fun percentOf(glass: GlassSettings): Int = read(glass)

    fun change(glass: GlassSettings, percent: Int): GlassSettings = write(glass, percent)
}

fun UserSettings.toGlassLook(tier: DeviceTier): GlassLook = GlassLook(
    material = glassModeOn(tier)?.material ?: GlassMaterial.Plain,
    transparency = glass.transparency / PERCENTS,
    blur = glass.blur / PERCENTS,
    refraction = glass.refraction / PERCENTS,
    highlight = glass.highlight / PERCENTS
)