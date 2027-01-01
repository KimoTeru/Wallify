package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.blur.LocalHazeState
import org.kimoteru.wallify.core.designsystem.ui.blur.frostedBackdrop
import org.kimoteru.wallify.core.designsystem.ui.blur.liquidBackdrop
import org.kimoteru.wallify.core.designsystem.ui.click.debouncedClickable
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIf
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIfComposable
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.nav_menu

/** The mouse may slip off the edge of the open menu for a moment, so the menu waits before it folds. */
private const val HOVER_FOLD_DELAY_MILLIS = 200L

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
    val interactionSource = remember { MutableInteractionSource() }
    val isHeldOpen = rememberIsHeldOpen(interactionSource, onFold = { onExpansionChange(false) })
    val isOpen = isExpanded || isHeldOpen
    val opening = rememberPanelOpening(isOpen)

    val hasGlass = LocalHazeState.current != null
    val isLiquid = hasGlass && LocalGlassLook.current.material == GlassMaterial.Liquid

    Box(
        modifier = modifier.hoverable(interactionSource),
        contentAlignment = Alignment.BottomStart
    ) {
        if (hasGlass && opening.isVisible) PanelShadow(opening)

        // Under the whole panel no glass of the button is seen, but it would be drawn on every frame of a scroll.
        if (isLiquid && !opening.isOpened) LiquidRailGlass(opening)

        RailButton(
            hasOwnGlass = !isLiquid && !opening.isOpened,
            opening = opening,
            item = items.getOrNull(selectedIndex),
            isCovered = isOpen,
            onClick = { onExpansionChange(true) }
        )

        if (opening.isVisible) {
            RailPanel(
                opening = opening,
                isLiquid = isLiquid,
                items = items,
                selectedIndex = selectedIndex,
                onSelect = onSelect,
                header = header
            )
        }
    }
}

/**
 * Whether the mouse holds the menu open. It folds, with [onFold], a moment after the mouse has left. A finger never
 * hovers: with a touch only taps open and fold the menu. A chosen tab does not fold it under the mouse, or it would
 * open again at the next move.
 */
@Composable
private fun rememberIsHeldOpen(
    interactionSource: MutableInteractionSource,
    onFold: () -> Unit
): Boolean {
    val isHovered by interactionSource.collectIsHoveredAsState()

    var isHeldOpen by remember { mutableStateOf(false) }
    LaunchedEffect(isHovered, onFold) {
        if (isHovered) {
            isHeldOpen = true
        } else if (isHeldOpen) {
            delay(HOVER_FOLD_DELAY_MILLIS)
            isHeldOpen = false
            onFold()
        }
    }

    return isHeldOpen
}

@Composable
private fun BoxScope.PanelShadow(opening: PanelOpening) {
    Box(
        modifier = Modifier
            .matchParentSize()
            .fade { opening.endAlpha }
            .glassShadow(RoundedCornerShape(opening.panelCorner))
    )
}

/** One piece of glass for the button and the panel: it grows from one to the other. */
@Composable
private fun BoxScope.LiquidRailGlass(opening: PanelOpening) {
    Box(
        modifier = Modifier
            .size(opening.buttonSize)
            .fade { opening.buttonAlpha }
            .glassShadow(CircleShape)
    )

    Box(modifier = Modifier.matchParentSize(), contentAlignment = Alignment.BottomStart) {
        Box(
            modifier = Modifier
                .growToPanel(opening)
                .liquidBackdrop(RoundedCornerShape(opening.panelCorner))
        )
    }
}

@Composable
private fun RailButton(
    hasOwnGlass: Boolean,
    opening: PanelOpening,
    item: GlassNavItem?,
    isCovered: Boolean,
    onClick: () -> Unit
) {
    val menuLabel = stringResource(Res.string.nav_menu)

    Box(
        modifier = Modifier
            .size(opening.buttonSize)
            .applyIfComposable(hasOwnGlass) {
                fade { opening.buttonAlpha }.glassSurface(GlassLevel.Frosted, CircleShape)
            }
            .clip(CircleShape)
            // Under the open panel the button is not there for a screen reader.
            .applyIf(isCovered) { clearAndSetSemantics {} }
            .semantics { contentDescription = menuLabel }
            .debouncedClickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(modifier = Modifier.fade { opening.iconAlpha }) { item?.icon?.invoke() }
    }
}

@Composable
private fun RailPanel(
    opening: PanelOpening,
    isLiquid: Boolean,
    items: List<GlassNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    header: (@Composable ColumnScope.() -> Unit)?
) {
    val appSize = AppTheme.size
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding

    Column(
        modifier = Modifier
            .openPanel(opening)
            // Liquid glass turns matte at the end, like every panel with text (`GlassLevel.Panel`).
            .frostedBackdrop(alpha = { if (isLiquid) opening.endAlpha else 1f })
            .width(appSize.navigation.drawerWidth)
            .background(LocalGlassLook.current.tone(appColor.glass.panel))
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
                enabled = !opening.isMoving,
                onClick = { onSelect(index) }
            )
        }
    }
}