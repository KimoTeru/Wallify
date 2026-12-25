package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.blur.GlassBackdrop
import org.kimoteru.wallify.core.designsystem.ui.blur.LocalHazeState
import org.kimoteru.wallify.core.designsystem.ui.blur.frostedBackdrop
import org.kimoteru.wallify.core.designsystem.ui.blur.liquidBackdrop
import org.kimoteru.wallify.core.designsystem.ui.click.debouncedClickable
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIfComposable
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIfNotNull

/**
 * Step of a glass surface. [Sub], [Standard] and [Elevated] are plain tones: recessed panes, regular cards and raised
 * controls. [Floating] (buttons and the search over photos) and [Frosted] (the dock, the menu button) are real glass of
 * the material the user has chosen ([GlassLook]). [Panel] is always matte and denser: a panel with several lines of
 * text over a photo (the open menu, the facts of a photo) is not readable on clear glass. [Sheet] is the tone of a
 * sheet or a dialog, whose backdrop is blurred already, and [Solid] is opaque. Real glass costs a pass on every frame
 * of the scroll, so it is only for the few elements that float over photos, never for the cards of a list.
 */
enum class GlassLevel {
    Sub,
    Standard,
    Elevated,
    Floating,
    Frosted,
    Panel,
    Sheet,
    Solid
}

/** Side of the hairline on [glassSurface]. [Start] and [End] follow the layout direction. */
enum class GlassEdge {
    Start,
    Top,
    End,
    Bottom;

    companion object {
        /** Every side. The line then follows the shape, brighter along the top. */
        val All: Set<GlassEdge> = entries.toSet()
    }
}

/**
 * Surface of the app: a tone that stands on the background without a line around it. [edges] adds a hairline to the
 * chosen sides where a surface has to be cut off from what is beside it. The shape clips the content too. Real glass
 * ([GlassLevel.Floating] and [GlassLevel.Frosted]) with rounded corners has a soft shadow and ignores [edges]. Inside a
 * scrolling content it needs a [GlassBackdrop]; without a source to sample it is a dense tone.
 */
@Composable
fun Modifier.glassSurface(
    level: GlassLevel = GlassLevel.Standard,
    shape: Shape = RoundedCornerShape(AppTheme.corner.medium),
    edges: Set<GlassEdge> = emptySet()
): Modifier {
    val appBorderWidth = AppTheme.borderWidth
    val appGlass = AppTheme.color.glass

    val look = LocalGlassLook.current
    val isRealGlass = LocalHazeState.current != null &&
        (level == GlassLevel.Frosted || level == GlassLevel.Floating || level == GlassLevel.Panel)

    if (isRealGlass && shape is RoundedCornerShape) return realGlass(look = look, level = level, shape = shape)

    val fill = when (level) {
        GlassLevel.Sub -> appGlass.sub
        GlassLevel.Standard -> appGlass.standard
        GlassLevel.Elevated -> appGlass.elevated
        GlassLevel.Floating, GlassLevel.Sheet -> look.tone(appGlass.floating)
        GlassLevel.Frosted -> look.tone(appGlass.dock)
        GlassLevel.Panel -> look.tone(appGlass.panel)
        GlassLevel.Solid -> appGlass.solid
    }
    // Every card and chip has a surface: the brush of its hairline is built once per scheme.
    val edgeBrush = remember(appGlass.edgeTop, appGlass.edge) {
        Brush.verticalGradient(listOf(appGlass.edgeTop, appGlass.edge))
    }

    return this
        .clip(shape)
        .applyIfComposable(level == GlassLevel.Frosted) { frostedBackdrop() }
        .background(fill)
        .glassEdges(
            edges = edges,
            shape = shape,
            width = appBorderWidth.small,
            brush = edgeBrush
        )
}

/** The glass of the user's choice. Only a soft shadow lifts it off the photo, there is no line around it. */
@Composable
private fun Modifier.realGlass(
    look: GlassLook,
    level: GlassLevel,
    shape: RoundedCornerShape
): Modifier {
    val appAlpha = AppTheme.alpha
    val appColor = AppTheme.color
    val appElevation = AppTheme.elevation

    val shadowColor = appColor.basic.black.copy(alpha = appAlpha.smallSpecial)
    val shadow = remember(appElevation, shadowColor) {
        Shadow(
            radius = appElevation.largeExtra,
            color = shadowColor,
            offset = DpOffset(x = 0.dp, y = appElevation.small)
        )
    }
    val lifted = dropShadow(shape = shape, shadow = shadow)

    val isPanel = level == GlassLevel.Panel

    // Liquid glass draws its own soft edge, a little outside the shape too: the clip after it is only for the content.
    if (look.material == GlassMaterial.Liquid && !isPanel) return lifted.liquidBackdrop(shape).clip(shape)

    return lifted
        .clip(shape)
        .frostedBackdrop()
        .background(look.tone(if (isPanel) appColor.glass.panel else appColor.glass.dock))
}

/**
 * The hairline on the chosen [edges]. The outline and the clip of the sides are built once per size
 * ([drawWithCache]): a bar over a scrolling list redraws on every frame and would build them again each time.
 */
private fun Modifier.glassEdges(
    edges: Set<GlassEdge>,
    shape: Shape,
    width: Dp,
    brush: Brush
): Modifier = when {
    edges == GlassEdge.All -> border(width = width, brush = brush, shape = shape)
    edges.isEmpty() -> this
    else -> drawWithCache {
        val stroke = width.toPx()
        val full = shape.createOutline(size, layoutDirection, this)
        val topReach = maxOf(stroke, full.cornerReach(top = true))
        val bottomReach = maxOf(stroke, full.cornerReach(top = false))
        val outline = shape.createOutline(
            Size((size.width - stroke).coerceAtLeast(0f), (size.height - stroke).coerceAtLeast(0f)),
            layoutDirection,
            this
        )
        val left = if (layoutDirection == LayoutDirection.Ltr) GlassEdge.Start else GlassEdge.End
        val right = if (layoutDirection == LayoutDirection.Ltr) GlassEdge.End else GlassEdge.Start
        val sideTop = if (GlassEdge.Top in edges) 0f else topReach.coerceAtMost(size.height)
        val sideBottom = if (GlassEdge.Bottom in edges) size.height else (size.height - stroke).coerceAtLeast(sideTop)
        val clip = Path().apply {
            if (GlassEdge.Top in edges) {
                addRect(Rect(0f, 0f, size.width, topReach.coerceAtMost(size.height)))
            }
            if (GlassEdge.Bottom in edges) {
                addRect(Rect(0f, (size.height - bottomReach).coerceAtLeast(0f), size.width, size.height))
            }
            if (sideBottom > sideTop) {
                if (left in edges) addRect(Rect(0f, sideTop, stroke, sideBottom))
                if (right in edges) addRect(Rect(size.width - stroke, sideTop, size.width, sideBottom))
            }
        }
        val strokeStyle = Stroke(width = stroke)

        onDrawWithContent {
            drawContent()

            clipPath(clip) {
                translate(left = stroke / 2f, top = stroke / 2f) {
                    drawOutline(outline = outline, brush = brush, style = strokeStyle)
                }
            }
        }
    }
}

private fun Outline.cornerReach(top: Boolean): Float {
    val rounded = this as? Outline.Rounded ?: return 0f
    val left = if (top) rounded.roundRect.topLeftCornerRadius else rounded.roundRect.bottomLeftCornerRadius
    val right = if (top) rounded.roundRect.topRightCornerRadius else rounded.roundRect.bottomRightCornerRadius
    return maxOf(left.y, right.y)
}

/** Card on a glass surface. Clickable when [onClick] is set. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    level: GlassLevel = GlassLevel.Standard,
    corners: Dp = AppTheme.corner.medium,
    paddingValues: PaddingValues = PaddingValues(AppTheme.padding.largeSpecial),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .glassSurface(level = level, shape = RoundedCornerShape(corners))
            .applyIfNotNull {
                onClick?.let { callback -> debouncedClickable(role = Role.Button, onClick = callback) }
            }
            .padding(paddingValues),
        content = content
    )
}