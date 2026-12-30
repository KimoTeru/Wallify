package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.withAlpha
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.animateColor
import org.kimoteru.wallify.core.designsystem.ui.click.debouncedClickable
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcon
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIfNotNull
import org.kimoteru.wallify.core.designsystem.ui.window.LocalWindowCaption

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
    val appSize = AppTheme.size
    val appCorner = AppTheme.corner
    val appPadding = AppTheme.padding

    val footerStart = items.size - footerCount

    Column(
        modifier = modifier
            .width(appSize.navigation.drawerWidth)
            .fillMaxHeight()
            .glassSurface(GlassLevel.Standard, RoundedCornerShape(appCorner.panel))
            .padding(appPadding.mediumSpecial),
        verticalArrangement = Arrangement.spacedBy(appPadding.smallExtra)
    ) {
        DrawerTitle(title = title)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(appPadding.smallExtra)
        ) {
            DrawerRows(
                items = items.take(footerStart),
                firstIndex = 0,
                selectedIndex = selectedIndex,
                onSelect = onSelect
            )

            content()
        }

        DrawerRows(
            items = items.drop(footerStart),
            firstIndex = footerStart,
            selectedIndex = selectedIndex,
            onSelect = onSelect
        )
    }
}

/** The name at the top of the drawer; it stands clear of the window buttons and moves the window. */
@Composable
private fun DrawerTitle(title: String) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    val caption = LocalWindowCaption.current

    Text(
        modifier = Modifier
            .fillMaxWidth()
            .applyIfNotNull { caption.dragModifier }
            .padding(
                start = appPadding.mediumSpecial,
                top = if (caption.startWidth > 0.dp) caption.height else appPadding.small,
                bottom = appPadding.medium
            ),
        text = title,
        style = appTypography.h4.bold,
        color = appColor.text.title
    )
}

/** Rows of a part of the destinations, [firstIndex] is the place of its first one among all of them. */
@Composable
private fun DrawerRows(
    items: List<GlassNavItem>,
    firstIndex: Int,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    items.forEachIndexed { index, item ->
        GlassDrawerItem(
            item = item,
            selected = firstIndex + index == selectedIndex,
            onClick = { onSelect(firstIndex + index) }
        )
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
    val appSize = AppTheme.size
    val appAlpha = AppTheme.alpha
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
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