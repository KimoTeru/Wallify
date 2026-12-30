package org.kimoteru.wallify.feature.main.presentation.ui.utils

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.DockScroll
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassDock
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassNavItem

/** The dock of a phone: it gets smaller and grows back with the scroll of the screens. */
@Composable
internal fun MainDock(
    modifier: Modifier = Modifier,
    scroll: DockScroll,
    items: List<GlassNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val appSize = AppTheme.size
    val appPadding = AppTheme.padding

    GlassDock(
        modifier = modifier
            // A window without the bar of the system still needs a gap at its edge.
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets(bottom = appPadding.small)))
            .padding(
                start = appPadding.medium,
                end = appPadding.medium,
                bottom = appSize.navigation.dockInset
            ),
        items = items,
        selectedIndex = selectedIndex,
        squeeze = scroll::squeeze,
        onSelect = onSelect
    )
}