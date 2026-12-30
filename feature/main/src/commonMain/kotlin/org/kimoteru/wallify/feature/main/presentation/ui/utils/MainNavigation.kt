package org.kimoteru.wallify.feature.main.presentation.ui.utils

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.ui.adaptive.WindowType
import org.kimoteru.wallify.core.designsystem.ui.glass.DockScroll
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassNavItem
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.UiEvent
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.UiState

/** The navigation over the screens: the dock in a narrow window, the rail in a wider one. */
@Composable
internal fun BoxScope.MainNavigation(
    windowType: WindowType,
    uiState: UiState,
    dockScroll: DockScroll,
    obtainEvent: (UiEvent) -> Unit
) {
    val items = uiState.tabs.map { tab -> GlassNavItem(tab.icon, stringResource(tab.label)) }
    val selectedIndex = uiState.tabs.indexOf(uiState.selectedTab)
    val isCompact = windowType == WindowType.Compact

    if (isCompact) {
        MainDock(
            modifier = Modifier.align(Alignment.BottomCenter),
            scroll = dockScroll,
            items = items,
            selectedIndex = selectedIndex,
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