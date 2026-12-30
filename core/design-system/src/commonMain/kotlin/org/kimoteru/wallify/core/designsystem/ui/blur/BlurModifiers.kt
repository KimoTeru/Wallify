package org.kimoteru.wallify.core.designsystem.ui.blur

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeInputSharing
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.glass.GlassOptics
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.OpticalSizeValue
import dev.chrisbanes.haze.glass.hazeGlass
import dev.chrisbanes.haze.hazeSource
import org.kimoteru.wallify.core.designsystem.extensions.half
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.compositions.GlassColors
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLook
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassMaterial
import org.kimoteru.wallify.core.designsystem.ui.glass.LocalGlassLook
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIfNotNull

/** A background darker than this is the night scheme. */
private const val NIGHT_LUMINANCE = 0.5f

/** How much richer the colors under frosted glass are than in the photo. */
private const val FROSTED_SATURATION = 1.8f

/*
 * The drawn liquid glass: the strengths of `GlassStyle` at the middle of every setting of the user. The white points
 * and the contrast are the least that keep the icons and the bold text readable (3:1) over a white photo at night and
 * a black one by day. At night the contrast takes a half of the work: the white point alone turns the glass over a
 * dark photo black.
 */

/** How much the night scheme darkens the light areas under the glass. */
private const val NIGHT_WHITE_POINT = -0.32f

/** How much the night scheme softens the contrast under the glass. */
private const val NIGHT_CONTRAST = -0.3f

/** How much the day scheme lightens the dark areas under the glass. */
private const val DAY_WHITE_POINT = 0.4f

/** How much richer the colors under liquid glass are than in the photo. */
private const val LIQUID_CHROMA = 1.4f

/** How much of the colors around the glass it takes on. */
private const val LIQUID_AMBIENT = 0.08f

/** The strength of the glint along the edge. */
private const val LIQUID_SPECULAR = 0.4f

/** How strongly the edge of the glass bends what is under it. */
internal const val LIQUID_REFRACTION = 0.85f

/** The edge melts into the photo over this distance: a hard one shows steps on the curves. */
private val LiquidEdge = 1.5.dp

/** The filter that makes the colors under frosted glass richer. */
private val VividColors = HazeColorEffect.colorFilter(
    ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(FROSTED_SATURATION) })
)

/** Strength of the blur, mapped to `AppTheme.blur`. */
enum class BlurLevel {
    Small,
    Medium,
    Large
}

/**
 * Marks the content of a screen that the frosted bars and the overlays blur: the list or the column under the top
 * bar, never the bars themselves. One per screen, and the bars and overlays are its siblings, not its children:
 * an effect cannot sample a source it lies in. Without a blur it only gives the screen its background: while two
 * screens replace each other, the old one would be seen through the new one.
 *
 * The top bar and the dock sample the same scrolling content on every frame; with
 * [HazeInputSharing.Auto] Android renders it once for both instead of once per bar. Other platforms do not reuse the
 * render, and there `Auto` stays the default `Never`. A source records nothing while no effect samples it.
 *
 * The background of the screen belongs to the source: where the content leaves a gap between two photos, the glass
 * would have nothing to blur and would show the sharp gap through itself.
 */
@OptIn(ExperimentalHazeApi::class)
@Composable
fun Modifier.blurSource(): Modifier {
    val appColor = AppTheme.color

    val cover = LocalScreenCover.current
    val hazeState = LocalHazeState.current
    val key = LocalBlurKey.current

    val background = appColor.basic.background

    return applyIfNotNull { hazeState?.let { hazeSource(it, key = key, inputSharing = HazeInputSharing.Auto) } }
        .drawBehind { drawRect(color = background, alpha = cover?.value ?: 1f) }
}

/**
 * Frosted glass of a panel over scrolling content: the content under it, blurred, on an opaque base color, otherwise
 * the sharp content shows through the blurred copy and the panel only looks translucent. The colors under the glass
 * are richer than the photo itself: a plain blur mixes them into gray, and the panel looks like a matte film. The
 * surface puts its own tint over it. Without a [BlurHost] it draws nothing, and the surface stays translucent.
 */
@Composable
internal fun Modifier.frostedBackdrop(level: BlurLevel = BlurLevel.Large): Modifier {
    val appBlur = AppTheme.blur
    val appColor = AppTheme.color

    val hazeState = LocalHazeState.current ?: return this

    val radius = LocalGlassLook.current.blurRadius(level.radius(appBlur.small, appBlur.medium, appBlur.large))
    val base = appColor.basic.background

    val style = remember(radius, base) {
        HazeBlurStyle {
            blurRadius(radius)
            noiseFactor(0f)
            backgroundColor(base)
            colorEffects(listOf(VividColors))
        }
    }

    // A bar redraws on every frame of the scroll; at its radius the lowest input quality looks the same and costs
    // much less (Haze performance guide).
    return this.hazeBlur(
        input = rememberGlassInput(hazeState),
        style = style,
        performanceMode = HazePerformanceMode.Performance
    )
}

/**
 * Liquid glass of a panel over photos: the content under it is softened and bends at the edges of [shape], and a soft
 * light lies on it. The scheme of the app sets the tone: at night it dims what is under the glass, by day it brightens
 * it, and the icons stay readable over any photo. How strong all of it is, the user chooses ([GlassLook]). Where the
 * platform cannot bend, the dense [GlassColors.dock] tone takes over. The soft edge belongs to the glass, so nothing
 * outside may clip it. Without a [BlurHost] the surface is only tinted.
 */
@Composable
internal fun Modifier.liquidBackdrop(shape: RoundedCornerShape): Modifier {
    val appBlur = AppTheme.blur
    val appColor = AppTheme.color

    val look = LocalGlassLook.current
    val fallback = look.tone(appColor.glass.dock)
    val hazeState = LocalHazeState.current ?: return this.background(fallback, shape)

    val radius = look.blurRadius(appBlur.smallExtra.half)
    val tint = look.tone(appColor.glass.liquid)
    val isNight = appColor.basic.background.luminance() < NIGHT_LUMINANCE

    // The optics are measured by Haze on the clear glass of iOS, the variant for controls over photos. There is no
    // outline and no rim: the eye finds the glass by the bent and softened photo. The fine detail of the refraction is
    // a pass of its own on every frame of the scroll and is not seen on such a panel.
    val style = remember(shape, look, radius, tint, fallback, isNight) {
        GlassStyle {
            shape(shape)
            tint(tint)
            fallbackColor(fallback)
            whitePoint(look.dimming(if (isNight) NIGHT_WHITE_POINT else DAY_WHITE_POINT))
            contrast(look.dimming(if (isNight) NIGHT_CONTRAST else 0f))
            chromaMultiplier(LIQUID_CHROMA)
            ambientResponse(LIQUID_AMBIENT)
            specularIntensity(look.scaled(LIQUID_SPECULAR, by = look.highlight))
            edgeSoftness(LiquidEdge)
            edgeShadow(Color.Transparent)
            edgeOutline(Color.Transparent, 0.dp)
            rimHighlight(0f, 0.dp, sides = 0f)
            optics(
                GlassOptics.clear.copy(
                    refractionStrength = look.scaled(LIQUID_REFRACTION, by = look.refraction),
                    blurRadius = OpticalSizeValue.Fixed(radius),
                    refractionDetailIntensity = 0f
                )
            )
        }
    }

    return this.hazeGlass(
        input = rememberGlassInput(hazeState),
        style = style,
        performanceMode = HazePerformanceMode.Performance
    )
}

/**
 * Draws a blurred copy of the screen behind this surface instead of a dim scrim: the backdrop of a sheet or a
 * dialog. [alpha] fades the effect in and out (0f is invisible, 1f is fully applied), so dialogs and sheets can
 * animate it.
 *
 * Without a [BlurHost], or where the platform cannot blur, it falls back to a translucent dark scrim.
 */
@Composable
fun Modifier.blurBackdrop(
    level: BlurLevel = BlurLevel.Medium,
    alpha: Float = 1f
): Modifier {
    val appBlur = AppTheme.blur
    val appAlpha = AppTheme.alpha
    val appColor = AppTheme.color

    val currentAlpha = rememberUpdatedState(alpha)
    val hazeState = LocalHazeState.current

    val radius = level.radius(appBlur.small, appBlur.medium, appBlur.large)
    val scrim = appColor.basic.black.copy(alpha = appAlpha.largeSpecial)

    return if (hazeState == null) {
        background(scrim.copy(alpha = scrim.alpha * alpha))
    } else {
        blurredScrim(hazeState = hazeState, radius = radius, scrim = scrim, alpha = { currentAlpha.value })
    }
}

/** The blurred and dimmed copy of the screen; [scrim] dims it where the platform cannot blur. */
@Composable
private fun Modifier.blurredScrim(
    hazeState: HazeState,
    radius: Dp,
    scrim: Color,
    alpha: () -> Float
): Modifier {
    val appColor = AppTheme.color

    // The screen background lies under the blur source, so the blurred copy is translucent where the screen
    // draws nothing, and the sharp content shows through it as a ghost. An opaque base color behind the blur
    // closes that, the scrim then dims it evenly (dark on the day scheme too, or a white dialog would not stand out),
    // and no noise keeps it clean.
    val base = appColor.basic.background
    val tint = appColor.glass.scrim

    // The alpha is asked for on every frame of the fade, so the style is not built again for it.
    val style = remember(radius, base, tint, scrim) {
        HazeBlurStyle {
            blurRadius(radius)
            noiseFactor(0f)
            backgroundColor(base)
            colorEffects(listOf(HazeColorEffect.tint(tint)))
            fallbackColorEffect(HazeColorEffect.tint(scrim))
            alpha(alpha())
        }
    }

    return this.hazeBlur(
        input = HazeInput.Backdrop(hazeState),
        style = style
    )
}

/** Blurs a whole photo: a backdrop for something in front of it. The plain material leaves it sharp. */
@Composable
fun Modifier.blurContent(level: BlurLevel = BlurLevel.Large): Modifier {
    val appBlur = AppTheme.blur

    val isPlain = LocalGlassLook.current.material == GlassMaterial.Plain

    return if (isPlain) this else blur(level.radius(appBlur.small, appBlur.medium, appBlur.large))
}

/** The value of this level out of the three of the theme. */
private fun <T> BlurLevel.radius(
    small: T,
    medium: T,
    large: T
): T = when (this) {
    BlurLevel.Small -> small
    BlurLevel.Medium -> medium
    BlurLevel.Large -> large
}