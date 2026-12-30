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

/** One strength of the glass: its label, its field of the settings and the kinds of glass that have it. */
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

    /** The saved value of this strength, for its slider. */
    fun percentOf(glass: GlassSettings): Int = read(glass)

    /** The settings with this strength set to [percent], for saving. */
    fun change(glass: GlassSettings, percent: Int): GlassSettings = write(glass, percent)
}

/** The glass the design system draws by the saved settings on a device of [tier]. */
fun UserSettings.toGlassLook(tier: DeviceTier): GlassLook = GlassLook(
    material = glassModeOn(tier)?.material ?: GlassMaterial.Plain,
    transparency = glass.transparency / PERCENTS,
    blur = glass.blur / PERCENTS,
    refraction = glass.refraction / PERCENTS,
    highlight = glass.highlight / PERCENTS
)