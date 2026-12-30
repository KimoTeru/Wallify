package org.kimoteru.wallify.feature.feed.presentation.ui.utils

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.badge.DefaultBadge
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassIconButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLevel
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassSearchField
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassSegmentedControl
import org.kimoteru.wallify.core.designsystem.ui.glass.ScreenPadding
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.presentation.commands.AppCommand
import org.kimoteru.wallify.core.presentation.commands.CommandHandler
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_back
import org.kimoteru.wallify.core.resources.generated.resources.feed_filters_title
import org.kimoteru.wallify.core.resources.generated.resources.feed_search_hint
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.Tab
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiEvent
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiState

/** The search with its filters and, while results are shown, the choice of what is searched. */
@Composable
internal fun FeedBar(
    uiState: UiState,
    screenPadding: ScreenPadding,
    isCentered: Boolean,
    onBack: (() -> Unit)?,
    obtainEvent: (UiEvent) -> Unit
) {
    val appPadding = AppTheme.padding

    val searchFocus = remember { FocusRequester() }
    CommandHandler(AppCommand.Search) { searchFocus.requestFocus() }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(appPadding.mediumSpecial),
        // Over another screen the row starts at the edge, where the back button stands on every screen.
        horizontalAlignment = if (isCentered) Alignment.CenterHorizontally else Alignment.Start
    ) {
        SearchRow(
            modifier = Modifier.padding(if (isCentered) screenPadding.centeredHeader else screenPadding.startHeader),
            uiState = uiState,
            searchFocus = searchFocus,
            onBack = onBack,
            obtainEvent = obtainEvent
        )

        ResultTabs(uiState = uiState, screenPadding = screenPadding, isCentered = isCentered, obtainEvent = obtainEvent)
    }
}

/** The back button where there is somewhere to go, the search field and the button of the filters. */
@Composable
private fun SearchRow(
    modifier: Modifier = Modifier,
    uiState: UiState,
    searchFocus: FocusRequester,
    onBack: (() -> Unit)?,
    obtainEvent: (UiEvent) -> Unit
) {
    val appSize = AppTheme.size
    val appPadding = AppTheme.padding

    Row(
        modifier = modifier.widthIn(max = appSize.panel.contentMaxWidth),
        horizontalArrangement = Arrangement.spacedBy(appPadding.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        onBack?.let { callback ->
            GlassIconButton(
                icon = AppIcons.Back,
                contentDescription = stringResource(Res.string.common_back),
                level = GlassLevel.Floating,
                onClick = callback
            )
        }

        GlassSearchField(
            modifier = Modifier.weight(1f),
            value = uiState.queryInput,
            onValueChange = { obtainEvent(UiEvent.UpdateQuery(it)) },
            hint = stringResource(Res.string.feed_search_hint),
            onSearch = { obtainEvent(UiEvent.Search) },
            onClear = { obtainEvent(UiEvent.ClearQuery) },
            level = GlassLevel.Floating,
            focusRequester = searchFocus
        )

        if (uiState.selectedTab == Tab.Photos) FiltersButton(uiState = uiState, obtainEvent = obtainEvent)
    }
}

/** What is searched: the tabs open under the search when it is sent, and the results move down after them. */
@Composable
private fun ResultTabs(
    uiState: UiState,
    screenPadding: ScreenPadding,
    isCentered: Boolean,
    obtainEvent: (UiEvent) -> Unit
) {
    val appSize = AppTheme.size
    val appDurationAnim = AppTheme.durationAnim

    AnimatedVisibility(
        visible = uiState.isSearching,
        enter = expandVertically(tween(appDurationAnim.small)) + fadeIn(tween(appDurationAnim.small)),
        exit = shrinkVertically(tween(appDurationAnim.small)) + fadeOut(tween(appDurationAnim.small))
    ) {
        GlassSegmentedControl(
            modifier = Modifier
                // The same margins as the search above, so both end at the same edges.
                .padding(
                    start = if (isCentered) screenPadding.centeredSide else screenPadding.start,
                    end = if (isCentered) screenPadding.centeredSide else screenPadding.headerEnd
                )
                .widthIn(max = appSize.panel.contentMaxWidth)
                .fillMaxWidth(),
            options = uiState.tabs.map { tab -> stringResource(tab.label) },
            selectedIndex = uiState.tabs.indexOf(uiState.selectedTab),
            level = GlassLevel.Floating,
            onSelect = { index -> obtainEvent(UiEvent.SelectTab(uiState.tabs[index])) }
        )
    }
}

/** Opens the filters and shows how many of them are applied. */
@Composable
private fun FiltersButton(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    val appSize = AppTheme.size
    val appDurationAnim = AppTheme.durationAnim

    Box {
        GlassIconButton(
            icon = AppIcons.Tune,
            contentDescription = stringResource(Res.string.feed_filters_title),
            level = GlassLevel.Floating,
            onClick = { obtainEvent(UiEvent.ShowFilters) }
        )

        AnimatedVisibility(
            modifier = Modifier.align(Alignment.TopEnd),
            visible = uiState.filters.activeCount > 0,
            enter = scaleIn(tween(appDurationAnim.small)),
            exit = scaleOut(tween(appDurationAnim.small))
        ) {
            DefaultBadge(
                modifier = Modifier.size(appSize.icon.small),
                count = uiState.filters.activeCount
            )
        }
    }
}