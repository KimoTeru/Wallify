package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.withAlpha
import org.kimoteru.wallify.core.designsystem.ui.animation.SlidingDrop
import org.kimoteru.wallify.core.designsystem.ui.animation.rememberSlidingDrop
import org.kimoteru.wallify.core.designsystem.ui.animation.slidingDrop
import org.kimoteru.wallify.core.designsystem.ui.click.debouncedClickable
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcon

/** The icons get smaller with the dock, but less than it: they must still be told apart. */
private const val SQUEEZED_ICON_SCALE = 0.86f

/**
 * Floating capsule at the bottom of a phone screen. The screen reserves the room under its content. The items share
 * the width on a narrow phone; a soft platter slides under the chosen one. [squeeze] makes the dock smaller, 0 is the
 * whole one and 1 the smallest ([DockScroll]); it is read only in the layout and the layers, nothing is composed.
 */
@Composable
fun GlassDock(
    modifier: Modifier = Modifier,
    items: List<GlassNavItem>,
    selectedIndex: Int,
    squeeze: () -> Float = { 0f },
    onSelect: (Int) -> Unit
) {
    val appSize = AppTheme.size
    val appPadding = AppTheme.padding

    if (items.isNotEmpty()) {
        BoxWithConstraints(modifier = modifier) {
            val inset = appPadding.smallSpecial
            val wholeWidth = minOf(appSize.navigation.dockItemWidth, (maxWidth - inset * 2) / items.size)
            val squeezedWidth = minOf(appSize.navigation.dockSqueezedItemWidth, wholeWidth)
            val itemWidth = { lerp(wholeWidth, squeezedWidth, squeeze()) }
            val drop = rememberSlidingDrop(selectedIndex.coerceAtLeast(0))

            Box(
                modifier = Modifier
                    .sized(
                        height = {
                            lerp(appSize.navigation.dockHeight, appSize.navigation.dockSqueezedHeight, squeeze())
                        }
                    )
                    .glassSurface(GlassLevel.Frosted, CircleShape)
                    .padding(inset)
            ) {
                DockPlatter(drop = drop, itemWidth = itemWidth)

                Row {
                    items.forEachIndexed { index, item ->
                        GlassNavIcon(
                            modifier = Modifier
                                .sized(width = itemWidth)
                                .fillMaxHeight(),
                            item = item,
                            selected = index == selectedIndex,
                            squeeze = squeeze,
                            onClick = { onSelect(index) }
                        )
                    }
                }
            }
        }
    }
}

/** The size that may change on every frame: it is read only in the layout. `null` leaves a side as it is. */
internal fun Modifier.sized(
    width: (() -> Dp)? = null,
    height: (() -> Dp)? = null
): Modifier = layout { measurable, constraints ->
    val fixedWidth = width?.invoke()?.roundToPx()
    val fixedHeight = height?.invoke()?.roundToPx()
    val placeable = measurable.measure(
        constraints.copy(
            minWidth = fixedWidth ?: constraints.minWidth,
            maxWidth = fixedWidth ?: constraints.maxWidth,
            minHeight = fixedHeight ?: constraints.minHeight,
            maxHeight = fixedHeight ?: constraints.maxHeight
        )
    )

    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}

/** The soft platter under the chosen item of the dock, it flows to the next one as a drop. */
@Composable
private fun DockPlatter(drop: SlidingDrop, itemWidth: () -> Dp) {
    val appAlpha = AppTheme.alpha
    val appColor = AppTheme.color

    Box(
        modifier = Modifier
            .slidingDrop(drop = drop, step = itemWidth, width = itemWidth)
            .fillMaxHeight()
            .clip(CircleShape)
            .background(appColor.text.title.withAlpha(appAlpha.smallSpecial))
    )
}

/** One destination of the dock: its icon, which tells whether it is the chosen one. */
@Composable
private fun GlassNavIcon(
    modifier: Modifier = Modifier,
    item: GlassNavItem,
    selected: Boolean,
    squeeze: () -> Float = { 0f },
    onClick: () -> Unit
) {
    val appSize = AppTheme.size
    val appColor = AppTheme.color
    val appScale = AppTheme.scale

    // The chosen icon springs up a little; the value is read in the layer, the icon is not composed for it.
    val scale = animateFloatAsState(
        targetValue = if (selected) appScale.smallExtra else appScale.base,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "navIconScale"
    )

    Box(
        modifier = modifier
            .clip(CircleShape)
            .semantics { this.selected = selected }
            .debouncedClickable(role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        AppIcon(
            modifier = Modifier.graphicsLayer {
                val shown = scale.value * lerp(1f, SQUEEZED_ICON_SCALE, squeeze())
                scaleX = shown
                scaleY = shown
            },
            icon = item.icon,
            contentDescription = item.label,
            // One color for all: the photo shows through the glass, and an accent is lost on some of them.
            tint = appColor.text.title,
            size = appSize.icon.medium,
            isActive = selected
        )
    }
}