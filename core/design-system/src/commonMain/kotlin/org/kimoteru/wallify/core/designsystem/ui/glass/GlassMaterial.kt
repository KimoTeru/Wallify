package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.util.lerp

/** The middle of every setting of [GlassLook]: the glass as the design draws it. */
private const val MIDDLE = 0.5f

/** Tone of the densest and of the clearest glass: neither hides the photo fully nor leaves the text on it bare. */
private const val DENSEST_ALPHA = 0.95f

/** The part of its alpha that the tone keeps at the full transparency. */
private const val CLEAREST_SHARE = 0.3f

/**
 * What the panels over the content ([GlassLevel.Frosted], [GlassLevel.Floating]) are made of: [Frosted] blurs the
 * content under them, [Liquid] bends it at the edges like a lens and keeps it visible. [Plain] is for slow devices:
 * nothing is sampled, the panel is a dense tone without a shadow.
 */
enum class GlassMaterial {
    Plain,
    Frosted,
    Liquid
}

/**
 * The glass the user has set up: the [material] and four strengths from 0 to 1, each with the drawn design at 0.5.
 * [transparency] thins the tone, [blur] softens what is under the glass. Liquid glass also has [refraction], which
 * bends it at the edges, and [highlight], a line of light along the edge: it is off until the user wants it. The root
 * provides the look through [LocalGlassLook], like a theme.
 */
@Immutable
data class GlassLook(
    val material: GlassMaterial = GlassMaterial.Liquid,
    val transparency: Float = MIDDLE,
    val blur: Float = MIDDLE,
    val refraction: Float = MIDDLE,
    val highlight: Float = 0f
) {
    /** [color] of the scheme with the chosen transparency; without a blur only a dense tone keeps the text readable. */
    fun tone(color: Color): Color = color.copy(
        alpha = when {
            material == GlassMaterial.Plain -> maxOf(DENSEST_ALPHA, color.alpha)
            transparency < MIDDLE -> lerp(maxOf(DENSEST_ALPHA, color.alpha), color.alpha, transparency / MIDDLE)
            else -> lerp(color.alpha, color.alpha * CLEAREST_SHARE, (transparency - MIDDLE) / MIDDLE)
        }
    )

    /**
     * How much clear glass darkens or brightens the photo under it for the text to be read, a [strength] of the design.
     * It goes away with the last half of the transparency: the clearest glass only bends and softens.
     */
    fun dimming(strength: Float): Float = strength * ((1f - transparency) / MIDDLE).coerceAtMost(1f)

    /** [radius] of the design with the chosen blur: from none to twice as much. */
    fun blurRadius(radius: Dp): Dp = radius * (blur / MIDDLE)

    /** A [strength] of the design scaled by one of the settings, never more than the whole of it. */
    fun scaled(strength: Float, by: Float): Float = (strength * by / MIDDLE).coerceIn(0f, 1f)
}

/** The look chosen by the user; not static, so a move of a slider composes again only the glass that reads it. */
val LocalGlassLook = compositionLocalOf { GlassLook() }