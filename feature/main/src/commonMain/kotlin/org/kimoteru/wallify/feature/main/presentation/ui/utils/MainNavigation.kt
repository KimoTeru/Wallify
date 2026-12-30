package org.kimoteru.wallify.feature.main.presentation.ui.utils

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.adaptive.WindowType
import org.kimoteru.wallify.core.designsystem.ui.glass.DockScroll
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassDock
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassNavItem
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.UiEvent
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.UiState

@Composable
internal fun BoxScope.MainNavigation(
    windowType: WindowType,
    uiState: UiState,
    dockScroll: DockScroll,
    obtainEvent: (UiEvent) -> Unit
) {
    val appSize = AppTheme.size
    val appPadding = AppTheme.padding

    val items = uiState.tabs.map { tab -> GlassNavItem(tab.icon, stringResource(tab.label)) }
    val selectedIndex = uiState.tabs.indexOf(uiState.selectedTab)
    val isCompact = windowType == WindowType.Compact

    if (isCompact) {
        GlassDock(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                // A window without the bar of the system still needs a gap at its edge.
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets(bottom = appPadding.small)))
                .padding(
                    start = appPadding.medium,
                    end = appPadding.medium,
                    bottom = appSize.navigation.dockInset
                ),
            items = items,
            selectedIndex = selectedIndex,
            squeeze = dockScroll::squeeze,
            onSelect = { index -> obtainEvent(UiEvent.SelectTab(uiState.tabs[index])) }
        )
    }

    MainRail(
        modifier = Modifier.align(Alignment.BottomStart),
        isVisible = !isCompact,
        isExpanded = uiState.isRailExpanded,
        items = items,
        selectedIndex = selectedIndex,
        onExpansionChange = { obtainEvent(UiEvent.UpdateIsRailExpanded(isExpanded = it)) },
        onSelect = { index -> obtainEvent(UiEvent.SelectTab(uiState.tabs[index])) }
    )
}