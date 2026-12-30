package org.kimoteru.wallify.core.model.settings

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.kimoteru.wallify.core.model.photo.ImageQuality

/** Everything the user chose about the app; saved as one value, a new field gets a default. */
@Serializable
data class UserSettings(
    /** Language of the app and of photo search, one of [SupportedLanguages]. */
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

    @SerialName("animation_speed")
    val animationSpeed: AnimationSpeed = AnimationSpeed.Normal,

    @SerialName("motion")
    val motion: MotionSettings = MotionSettings(),

    @SerialName("haptics")
    val haptics: HapticSettings = HapticSettings(),

    @SerialName("photo_layout")
    val photoLayout: PhotoLayout = PhotoLayout.Masonry,

    /** Columns of the photo masonry and grid; `null` lets the window width decide. */
    @SerialName("photo_columns")
    val photoColumns: Int? = null,

    @SerialName("screen_layout")
    val screenLayout: ScreenLayout = ScreenLayout.Auto,

    /** Quality of the images in photo lists. */
    @SerialName("list_image_quality")
    val listImageQuality: ImageQuality = ImageQuality.Medium,

    /** Quality of the photo on its own screen. */
    @SerialName("detail_image_quality")
    val detailImageQuality: ImageQuality = ImageQuality.High,

    /** Quality of the file the user downloads. */
    @SerialName("download_image_quality")
    val downloadImageQuality: ImageQuality = ImageQuality.Original
) {
    companion object {
        /** What the user has who has changed nothing. */
        val Default: UserSettings = UserSettings()
    }
}

/** Color scheme of the app: [System] follows the device, [Night] and [Day] are chosen by the user. */
@Serializable
enum class ThemeMode { System, Night, Day }

/**
 * How heavy the drawing is: [Auto] follows the power of the device, [Light] has no glass and less motion, [Balanced]
 * has the matte glass only, [Full] draws everything the user has chosen.
 */
@Serializable
enum class GraphicsMode { Auto, Light, Balanced, Full }

/** Glass of the panels over the content: [Frosted] is matte, [Liquid] is clear and bends the content at its edges. */
@Serializable
enum class GlassMode { Frosted, Liquid }

/**
 * Strengths of the glass in percent; 50 is the glass as it is designed. [refraction] and [highlight] are only for
 * [GlassMode.Liquid], and the highlight, a line of light along the edge, is off by default.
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

/** Length of the transitions of the interface; [Off] switches the screens at once. */
@Serializable
enum class AnimationSpeed { Off, Fast, Normal, Slow }

/** Kinds of motion the user leaves on; [AnimationSpeed.Off] turns all of them off. */
@Serializable
data class MotionSettings(
    /** Changes of the screens, the flight of a photo from its card included. */
    @SerialName("transitions")
    val isEnabledTransitions: Boolean = true,

    /** Cards that come one after another. */
    @SerialName("entrances")
    val isEnabledEntrances: Boolean = true,

    /** Cards and buttons that shrink under the finger. */
    @SerialName("presses")
    val isEnabledPresses: Boolean = true,

    /** The photo of the day that lags behind the scroll. */
    @SerialName("parallax")
    val isEnabledParallax: Boolean = true
)

/** How strongly the device answers with a vibration; [Off] leaves it silent. */
@Serializable
enum class HapticStrength { Off, Light, Normal, Strong }

/** Kinds of vibration the user leaves on; [HapticStrength.Off] turns all of them off. */
@Serializable
data class HapticSettings(
    @SerialName("strength")
    val strength: HapticStrength = HapticStrength.Normal,

    /** Buttons and cards. */
    @SerialName("presses")
    val isEnabledPresses: Boolean = true,

    /** Tabs, switches, choices and the steps of a slider. */
    @SerialName("choices")
    val isEnabledChoices: Boolean = true,

    /** A pull that has gone far enough: a sheet lets go, a list refreshes. */
    @SerialName("gestures")
    val isEnabledGestures: Boolean = true,

    /** An action has ended well or has failed. */
    @SerialName("results")
    val isEnabledResults: Boolean = true
)

/**
 * Arrangement of the whole screen: [Auto] follows the window width, the others force the phone ([Compact]),
 * tablet ([Medium]) or desktop ([Expanded]) arrangement whatever the window size is.
 */
@Serializable
enum class ScreenLayout { Auto, Compact, Medium, Expanded }

/**
 * Default layout of photo lists: [Masonry] keeps the proportions of the photos, [Grid] makes every card the same
 * size, [List] shows large cards in one column.
 */
@Serializable
enum class PhotoLayout { Masonry, Grid, List }