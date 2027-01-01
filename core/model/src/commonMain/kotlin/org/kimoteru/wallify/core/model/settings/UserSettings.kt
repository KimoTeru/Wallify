package org.kimoteru.wallify.core.model.settings

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.kimoteru.wallify.core.model.photo.ImageQuality

/** Saved as one value, a new field gets a default. */
@Serializable
data class UserSettings(
    @SerialName("language_tag")
    val languageTag: String = SupportedLanguages.first().tag,

    @SerialName("theme_mode")
    val themeMode: ThemeMode = ThemeMode.System,

    @SerialName("graphics_mode")
    val graphicsMode: GraphicsMode = GraphicsMode.Auto,

    @SerialName("glass_mode")
    val glassMode: GlassMode = GlassMode.Liquid,

    @SerialName("glass")
    val glass: GlassSettings = GlassSettings(),

    /** `null` lets the power of the device decide. */
    @SerialName("animation_speed")
    val animationMode: AnimationMode? = null,

    @SerialName("motion")
    val motion: MotionSettings = MotionSettings(),

    @SerialName("haptics")
    val haptics: HapticSettings = HapticSettings(),

    @SerialName("photo_layout")
    val photoLayout: PhotoLayout = PhotoLayout.Masonry,

    /** `null` lets the window width decide. */
    @SerialName("photo_columns")
    val photoColumns: Int? = null,

    @SerialName("screen_layout")
    val screenLayout: ScreenLayout = ScreenLayout.Auto,

    @SerialName("list_image_quality")
    val listImageQuality: ImageQuality = ImageQuality.Medium,

    @SerialName("detail_image_quality")
    val detailImageQuality: ImageQuality = ImageQuality.High,

    @SerialName("download_image_quality")
    val downloadImageQuality: ImageQuality = ImageQuality.Original
) {
    companion object {
        val Default: UserSettings = UserSettings()
    }
}

@Serializable
enum class ThemeMode { System, Night, Day }

/**
 * [Auto] follows the power of the device, [Light] has no glass and less motion, [Balanced] has the matte glass only,
 * [Full] draws everything the user has chosen.
 */
@Serializable
enum class GraphicsMode { Auto, Light, Balanced, Full }

@Serializable
enum class GlassMode { Frosted, Liquid }

/**
 * Strengths in percent; 50 is the glass as it is designed. [refraction] and [highlight] are only for
 * [GlassMode.Liquid].
 */
@Serializable
data class GlassSettings(
    @SerialName("transparency")
    val transparency: Int = 50,

    @SerialName("blur")
    val blur: Int = 50,

    @SerialName("refraction")
    val refraction: Int = 50,

    @SerialName("highlight")
    val highlight: Int = 0
)

@Serializable
enum class AnimationMode { Off, On }

/** [AnimationMode.Off] turns all of them off. */
@Serializable
data class MotionSettings(
    @SerialName("transitions")
    val isEnabledTransitions: Boolean = true,

    @SerialName("entrances")
    val isEnabledEntrances: Boolean = true,

    @SerialName("presses")
    val isEnabledPresses: Boolean = true,

    @SerialName("parallax")
    val isEnabledParallax: Boolean = true
)

@Serializable
enum class HapticStrength { Off, Light, Normal, Strong }

/** [HapticStrength.Off] turns all of them off. */
@Serializable
data class HapticSettings(
    @SerialName("strength")
    val strength: HapticStrength = HapticStrength.Normal,

    @SerialName("presses")
    val isEnabledPresses: Boolean = true,

    /** Tabs, switches, choices and the steps of a slider. */
    @SerialName("choices")
    val isEnabledChoices: Boolean = true,

    /** A pull that has gone far enough: a sheet lets go, a list refreshes. */
    @SerialName("gestures")
    val isEnabledGestures: Boolean = true,

    @SerialName("results")
    val isEnabledResults: Boolean = true
)

@Serializable
enum class ScreenLayout { Auto, Compact, Medium, Expanded }

@Serializable
enum class PhotoLayout { Masonry, Grid, List }