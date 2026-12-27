package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.withAlpha
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.animateColor
import org.kimoteru.wallify.core.designsystem.ui.animation.rememberSlidingDrop
import org.kimoteru.wallify.core.designsystem.ui.animation.slidingDrop
import org.kimoteru.wallify.core.designsystem.ui.click.debouncedClickable
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcon
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIf
import org.kimoteru.wallify.core.designsystem.ui.window.LocalWindowCaption
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.nav_menu

/** The mouse may slip off the edge of the open menu for a moment, so the menu waits before it folds. */
private const val HOVER_FOLD_DELAY_MILLIS = 200L

/** The open menu comes out of the corner where its button stands. */
private const val MENU_START_SCALE = 0.92f
private val MenuCorner = TransformOrigin(pivotFractionX = 0f, pivotFractionY = 1f)

/** The icons get smaller with the dock, but less than it: they must still be told apart. */
private const val SQUEEZED_ICON_SCALE = 0.86f

/** Destination of the main navigation. */
@Immutable
data class GlassNavItem(
    val icon: ImageVector,
    val label: String
)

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
    val appAlpha = AppTheme.alpha
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appSize = AppTheme.size
    if (items.isEmpty()) return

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
            Box(
                modifier = Modifier
                    .slidingDrop(drop = drop, step = itemWidth, width = itemWidth)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(appColor.text.title.withAlpha(appAlpha.smallSpecial))
            )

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

/**
 * Menu in the bottom corner of a wide window. Folded ([isExpanded] is `false`) it is one round button with the icon of
 * the current destination, so it covers almost nothing. A panel with the names opens over it while the mouse is there
 * or on a tap. [header] sits above the destinations of the panel.
 *
 * The button and the panel are two pieces of glass, each of its own constant size. One piece that grows from the
 * button to the panel passes through squarish shapes, and its blur is built anew for every size, so it drops out on
 * some frames.
 */
@Composable
fun GlassRail(
    modifier: Modifier = Modifier,
    isExpanded: Boolean = true,
    items: List<GlassNavItem>,
    selectedIndex: Int,
    onExpansionChange: (Boolean) -> Unit = {},
    onSelect: (Int) -> Unit,
    header: (@Composable ColumnScope.() -> Unit)? = null
) {
    val appColor = AppTheme.color
    val appCorner = AppTheme.corner
    val appDurationAnim = AppTheme.durationAnim
    val appPadding = AppTheme.padding
    val appSize = AppTheme.size

    val currentOnExpansionChange by rememberUpdatedState(onExpansionChange)
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    // A finger never hovers: with a touch only taps open and fold the menu. A chosen tab does not fold it under the
    // mouse, or it would open again at the next move.
    var isHeldOpen by remember { mutableStateOf(false) }
    LaunchedEffect(isHovered) {
        if (isHovered) {
            isHeldOpen = true
        } else if (isHeldOpen) {
            delay(HOVER_FOLD_DELAY_MILLIS)
            isHeldOpen = false
            currentOnExpansionChange(false)
        }
    }
    val isOpen = isExpanded || isHeldOpen

    Box(
        modifier = modifier.hoverable(interactionSource),
        contentAlignment = Alignment.BottomStart
    ) {
        Box(
            modifier = Modifier
                .size(appSize.navigation.railWidth)
                .glassSurface(GlassLevel.Frosted, CircleShape)
                // Under the open panel the button is not there for a screen reader.
                .applyIf(isOpen) { clearAndSetSemantics {} }
                .debouncedClickable(role = Role.Button, onClick = { onExpansionChange(true) }),
            contentAlignment = Alignment.Center
        ) {
            items.getOrNull(selectedIndex)?.let { item ->
                AppIcon(
                    icon = item.icon,
                    contentDescription = stringResource(Res.string.nav_menu),
                    tint = appColor.text.title,
                    size = appSize.icon.medium
                )
            }
        }

        AnimatedVisibility(
            visible = isOpen,
            enter = fadeIn(tween(appDurationAnim.smallExtra)) +
                scaleIn(tween(appDurationAnim.smallExtra), MENU_START_SCALE, MenuCorner),
            exit = fadeOut(tween(appDurationAnim.smallExtra)) +
                scaleOut(tween(appDurationAnim.smallExtra), MENU_START_SCALE, MenuCorner)
        ) {
            Column(
                modifier = Modifier
                    .width(appSize.navigation.drawerWidth)
                    .glassSurface(GlassLevel.Panel, RoundedCornerShape(appCorner.panel))
                    .verticalScroll(rememberScrollState())
                    .padding(appPadding.small),
                verticalArrangement = Arrangement.spacedBy(appPadding.smallExtra)
            ) {
                header?.invoke(this)

                items.forEachIndexed { index, item ->
                    GlassDrawerItem(
                        item = item,
                        selected = index == selectedIndex,
                        // The panel opens under the mouse: a click meant for the button must not hit a row.
                        enabled = !transition.isRunning,
                        onClick = { onSelect(index) }
                    )
                }
            }
        }
    }
}

/**
 * Permanent navigation panel of a large window, as high as the window: the title, the destinations and [content] under
 * them (they scroll in a low window), and the last [footerCount] destinations at the bottom. On a desktop the window
 * buttons stand in its corner, and its title moves the window.
 */
@Composable
fun GlassDrawer(
    modifier: Modifier = Modifier,
    title: String,
    items: List<GlassNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    footerCount: Int = 0,
    content: @Composable ColumnScope.() -> Unit = {}
) {
    val appColor = AppTheme.color
    val appCorner = AppTheme.corner
    val appPadding = AppTheme.padding
    val appSize = AppTheme.size
    val appTypography = AppTheme.typography

    val caption = LocalWindowCaption.current
    val footerStart = items.size - footerCount

    Column(
        modifier = modifier
            .width(appSize.navigation.drawerWidth)
            .fillMaxHeight()
            .glassSurface(GlassLevel.Standard, RoundedCornerShape(appCorner.panel))
            .padding(appPadding.mediumSpecial),
        verticalArrangement = Arrangement.spacedBy(appPadding.smallExtra)
    ) {
        Text(
            modifier = Modifier
                .fillMaxWidth()
                .then(caption.dragModifier)
                .padding(
                    start = appPadding.mediumSpecial,
                    top = if (caption.startWidth > 0.dp) caption.height else appPadding.small,
                    bottom = appPadding.medium
                ),
            text = title,
            style = appTypography.h4.bold,
            color = appColor.text.title
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(appPadding.smallExtra)
        ) {
            items.take(footerStart).forEachIndexed { index, item ->
                GlassDrawerItem(
                    item = item,
                    selected = index == selectedIndex,
                    onClick = { onSelect(index) }
                )
            }

            content()
        }

        items.drop(footerStart).forEachIndexed { index, item ->
            GlassDrawerItem(
                item = item,
                selected = footerStart + index == selectedIndex,
                onClick = { onSelect(footerStart + index) }
            )
        }
    }
}

/** One row of a menu: a destination ([Role.Tab]) or something else that the panel opens ([role]). */
@Composable
fun GlassDrawerItem(
    modifier: Modifier = Modifier,
    item: GlassNavItem,
    selected: Boolean = false,
    enabled: Boolean = true,
    role: Role = Role.Tab,
    onClick: () -> Unit
) {
    val appAlpha = AppTheme.alpha
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appSize = AppTheme.size
    val appTypography = AppTheme.typography

    val background = animateColor(
        if (selected) appColor.text.title.withAlpha(appAlpha.smallSpecial) else Color.Transparent
    )
    // Clear glass lets the photo through, and an accent or a dimmed text is hard to read there: the fill marks the row.
    val contentColor = appColor.text.title

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(background)
            .semantics { this.selected = selected }
            .debouncedClickable(enabled = enabled, role = role, onClick = onClick)
            .padding(appPadding.mediumSpecial),
        horizontalArrangement = Arrangement.spacedBy(appPadding.mediumSpecial),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIcon(icon = item.icon, tint = contentColor, size = appSize.icon.mediumSpecial, isActive = selected)

        Text(
            text = item.label,
            style = appTypography.h6.semiBold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun GlassNavIcon(
    modifier: Modifier = Modifier,
    item: GlassNavItem,
    selected: Boolean,
    squeeze: () -> Float = { 0f },
    onClick: () -> Unit
) {
    val appColor = AppTheme.color
    val appScale = AppTheme.scale
    val appSize = AppTheme.size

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