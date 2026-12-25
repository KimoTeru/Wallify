package org.kimoteru.wallify.core.designsystem.ui.blur

import androidx.compose.animation.core.EaseInCubic
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.glass.GlassOptics
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.OpticalSizeValue
import dev.chrisbanes.haze.glass.hazeGlass
import dev.chrisbanes.haze.hazeSource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.withAlpha
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassMaterial
import org.kimoteru.wallify.core.designsystem.ui.glass.LocalGlassLook
import org.kimoteru.wallify.core.designsystem.ui.modifier.fadingEdge

/*
 * What is seen of the content under a header, from the top of it to the bottom: first only the blurred copy, which is
 * faint at the top and lets the title be read, then the sharp content takes over from it. The two are never strong at
 * the same place: both are translucent and would add up into a brighter band.
 */
private const val COPY_AT_TOP = 0.2f
private const val COPY_AT_TITLE = 0.55f
private const val SHARP_FROM = 0.7f

/**
 * The scrolling content that goes under a header with [headerGlass], [headerHeight] pixels high, and melts away over
 * the last [bottomFade] before the buttons. The sharp content is hidden under the header, or it would be seen through
 * its own blurred copy: the panel under both is translucent.
 */
internal fun Modifier.underHeader(
    state: HazeState,
    headerHeight: Int,
    bottomFade: Dp
): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithCache {
        val header = (headerHeight / size.height).coerceIn(0f, 1f)
        val bottom = (1f - bottomFade.toPx() / size.height).coerceIn(header, 1f)
        val fade = Brush.verticalGradient(
            0f to if (headerHeight == 0) Color.Black else Color.Transparent,
            header * SHARP_FROM to if (headerHeight == 0) Color.Black else Color.Transparent,
            header to Color.Black,
            bottom to Color.Black,
            1f to if (bottomFade > Dp.Hairline) Color.Transparent else Color.Black
        )

        onDrawWithContent {
            drawContent()
            drawRect(brush = fade, blendMode = BlendMode.DstIn)
        }
    }
    .hazeSource(state)

/**
 * A header without an edge: what scrolls under it ([underHeader]) is blurred the more, the higher it is, and melts into
 * the panel. The glass is the one the user has chosen: the matte one only blurs, the liquid one bends the content too.
 */
@Composable
internal fun Modifier.headerGlass(state: HazeState): Modifier {
    val appBlur = AppTheme.blur

    val look = LocalGlassLook.current
    if (look.material == GlassMaterial.Plain) return this

    val melt = remember {
        Brush.verticalGradient(
            0f to Color.Black.withAlpha(COPY_AT_TOP),
            SHARP_FROM to Color.Black.withAlpha(COPY_AT_TITLE),
            1f to Color.Transparent
        )
    }
    val isLiquid = look.material == GlassMaterial.Liquid
    val radius = look.blurRadius(if (isLiquid) appBlur.small else appBlur.medium)

    return this
        .fadingEdge(melt)
        .then(if (isLiquid) Modifier.liquidHeader(state, radius) else Modifier.frostedHeader(state, radius))
}

@Composable
private fun Modifier.frostedHeader(state: HazeState, radius: Dp): Modifier {
    val style = remember(radius) {
        HazeBlurStyle {
            blurRadius(radius)
            noiseFactor(0f)
            backgroundColor(Color.Transparent)
            progressive(TowardsTop)
        }
    }

    return this.hazeBlur(input = HazeInput.Backdrop(state), style = style)
}

@Composable
private fun Modifier.liquidHeader(state: HazeState, radius: Dp): Modifier {
    val appCorner = AppTheme.corner

    val look = LocalGlassLook.current
    val style = remember(look, radius, appCorner) {
        GlassStyle {
            shape(RoundedCornerShape(topStart = appCorner.panel, topEnd = appCorner.panel))
            tint(Color.Transparent)
            fallbackColor(Color.Transparent)
            whitePoint(0f)
            contrast(0f)
            chromaMultiplier(1f)
            ambientResponse(0f)
            specularIntensity(0f)
            edgeShadow(Color.Transparent)
            edgeOutline(Color.Transparent, 0.dp)
            rimHighlight(0f, 0.dp, sides = 0f)
            optics(
                GlassOptics.clear.copy(
                    refractionStrength = look.scaled(LIQUID_REFRACTION, by = look.refraction),
                    blurRadius = OpticalSizeValue.Fixed(radius),
                    progressive = TowardsTop
                )
            )
        }
    }

    return this.hazeGlass(input = HazeInput.Backdrop(state), style = style)
}

/** The blur stays strong under the title and lets go only at the bottom of the header. */
private val TowardsTop = HazeProgressive.verticalGradient(
    easing = EaseInCubic,
    startIntensity = 1f,
    endIntensity = 0f
)