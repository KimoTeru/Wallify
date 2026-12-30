package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.click.debouncedClickable
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcon
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIf
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.nav_menu

/** The mouse may slip off the edge of the open menu for a moment, so the menu waits before it folds. */
private const val HOVER_FOLD_DELAY_MILLIS = 200L

/** The open menu comes out of the corner where its button stands. */
private const val MENU_START_SCALE = 0.92f

/** The bottom start corner, where the button of the menu stands. */
private val MenuCorner = TransformOrigin(pivotFractionX = 0f, pivotFractionY = 1f)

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
    val appDurationAnim = AppTheme.durationAnim

    val interactionSource = remember { MutableInteractionSource() }
    val isHeldOpen = rememberIsHeldOpen(interactionSource, onFold = { onExpansionChange(false) })
    val isOpen = isExpanded || isHeldOpen

    Box(
        modifier = modifier.hoverable(interactionSource),
        contentAlignment = Alignment.BottomStart
    ) {
        RailButton(
            item = items.getOrNull(selectedIndex),
            isCovered = isOpen,
            onClick = { onExpansionChange(true) }
        )

        AnimatedVisibility(
            visible = isOpen,
            enter = fadeIn(tween(appDurationAnim.smallExtra)) +
                scaleIn(tween(appDurationAnim.smallExtra), MENU_START_SCALE, MenuCorner),
            exit = fadeOut(tween(appDurationAnim.smallExtra)) +
                scaleOut(tween(appDurationAnim.smallExtra), MENU_START_SCALE, MenuCorner)
        ) {
            RailPanel(
                items = items,
                selectedIndex = selectedIndex,
                // The panel opens under the mouse: a click meant for the button must not hit a row.
                isEnabled = !transition.isRunning,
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
    val currentOnFold by rememberUpdatedState(onFold)
    val isHovered by interactionSource.collectIsHoveredAsState()

    var isHeldOpen by remember { mutableStateOf(false) }
    LaunchedEffect(isHovered) {
        if (isHovered) {
            isHeldOpen = true
        } else if (isHeldOpen) {
            delay(HOVER_FOLD_DELAY_MILLIS)
            isHeldOpen = false
            currentOnFold()
        }
    }

    return isHeldOpen
}

/** The round button of the folded menu with the icon of the current destination [item]. */
@Composable
private fun RailButton(
    item: GlassNavItem?,
    isCovered: Boolean,
    onClick: () -> Unit
) {
    val appSize = AppTheme.size
    val appColor = AppTheme.color

    Box(
        modifier = Modifier
            .size(appSize.navigation.railWidth)
            .glassSurface(GlassLevel.Frosted, CircleShape)
            // Under the open panel the button is not there for a screen reader.
            .applyIf(isCovered) { clearAndSetSemantics {} }
            .debouncedClickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        item?.let { current ->
            AppIcon(
                icon = current.icon,
                contentDescription = stringResource(Res.string.nav_menu),
                tint = appColor.text.title,
                size = appSize.icon.medium
            )
        }
    }
}

/** The open menu: [header] and a row for every destination. */
@Composable
private fun RailPanel(
    items: List<GlassNavItem>,
    selectedIndex: Int,
    isEnabled: Boolean,
    onSelect: (Int) -> Unit,
    header: (@Composable ColumnScope.() -> Unit)?
) {
    val appSize = AppTheme.size
    val appCorner = AppTheme.corner
    val appPadding = AppTheme.padding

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
                enabled = isEnabled,
                onClick = { onSelect(index) }
            )
        }
    }
}