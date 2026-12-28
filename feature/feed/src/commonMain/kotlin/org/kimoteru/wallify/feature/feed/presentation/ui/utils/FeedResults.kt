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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.badge.DefaultBadge
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassIconButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLevel
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassSearchField
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassSegmentedControl
import org.kimoteru.wallify.core.designsystem.ui.glass.ScreenPadding
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.designsystem.ui.photo.LocalPhotoGridMode
import org.kimoteru.wallify.core.designsystem.ui.photo.PagingPhotoGrid
import org.kimoteru.wallify.core.designsystem.ui.photo.PhotoGridMode
import org.kimoteru.wallify.core.presentation.collection.CollectionCard
import org.kimoteru.wallify.core.presentation.commands.AppCommand
import org.kimoteru.wallify.core.presentation.commands.CommandHandler
import org.kimoteru.wallify.core.presentation.photo.PhotoCard
import org.kimoteru.wallify.core.presentation.photo.UserCard
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_back
import org.kimoteru.wallify.core.resources.generated.resources.common_photos_empty
import org.kimoteru.wallify.core.resources.generated.resources.feed_filters_title
import org.kimoteru.wallify.core.resources.generated.resources.feed_search_hint
import org.kimoteru.wallify.core.resources.generated.resources.feed_users_empty
import org.kimoteru.wallify.core.resources.generated.resources.profile_collections_empty
import org.kimoteru.wallify.feature.feed.presentation.components.FeedComponent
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
    val appDurationAnim = AppTheme.durationAnim
    val appPadding = AppTheme.padding
    val appSize = AppTheme.size

    val searchFocus = remember { FocusRequester() }
    CommandHandler(AppCommand.Search) { searchFocus.requestFocus() }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(appPadding.mediumSpecial),
        // Over another screen the row starts at the edge, where the back button stands on every screen.
        horizontalAlignment = if (isCentered) Alignment.CenterHorizontally else Alignment.Start
    ) {
        Row(
            modifier = Modifier
                .padding(if (isCentered) screenPadding.centeredHeader else screenPadding.startHeader)
                .widthIn(max = appSize.panel.contentMaxWidth),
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
                onValueChange = { obtainEvent(UiEvent.ChangeQuery(it)) },
                hint = stringResource(Res.string.feed_search_hint),
                onSearch = { obtainEvent(UiEvent.Search) },
                onClear = { obtainEvent(UiEvent.ClearQuery) },
                level = GlassLevel.Floating,
                focusRequester = searchFocus
            )

            if (uiState.selectedTab == Tab.Photos) FiltersButton(uiState = uiState, obtainEvent = obtainEvent)
        }

        // The tabs open under the search when it is sent, and the results move down after them.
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
}

@Composable
private fun FiltersButton(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    val appDurationAnim = AppTheme.durationAnim
    val appSize = AppTheme.size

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

/** The list of the chosen tab. Each is collected only while it is shown, so the other searches cost no requests. */
@Composable
internal fun FeedResults(
    uiState: UiState,
    component: FeedComponent,
    state: LazyStaggeredGridState,
    contentPadding: PaddingValues,
    obtainEvent: (UiEvent) -> Unit
) {
    when (uiState.selectedTab) {
        Tab.Photos -> ResultsGrid(
            paging = component.photos.collectAsLazyPagingItems(),
            itemKey = { card -> card.id },
            emptyText = Res.string.common_photos_empty,
            mode = LocalPhotoGridMode.current,
            uiState = uiState,
            state = state,
            contentPadding = contentPadding,
            obtainEvent = obtainEvent
        ) { card ->
            // The card is built by the logic and captures nothing from the state: typing in the search does not
            // compose the cards again.
            PhotoCard(
                card = card,
                onClick = { obtainEvent(UiEvent.OpenPhoto(card.id)) }
            )
        }

        Tab.Collections -> ResultsGrid(
            paging = component.collections.collectAsLazyPagingItems(),
            itemKey = { card -> card.id },
            emptyText = Res.string.profile_collections_empty,
            mode = PhotoGridMode.Grid,
            uiState = uiState,
            state = state,
            contentPadding = contentPadding,
            obtainEvent = obtainEvent
        ) { card ->
            CollectionCard(
                card = card,
                onClick = { obtainEvent(UiEvent.OpenCollection(card.id)) }
            )
        }

        Tab.Users -> ResultsGrid(
            paging = component.users.collectAsLazyPagingItems(),
            itemKey = { card -> card.username },
            emptyText = Res.string.feed_users_empty,
            mode = PhotoGridMode.List,
            isEdgeToEdge = false,
            uiState = uiState,
            state = state,
            contentPadding = contentPadding,
            obtainEvent = obtainEvent
        ) { card ->
            UserCard(
                card = card,
                onClick = { obtainEvent(UiEvent.OpenUser(card.username)) }
            )
        }
    }
}

/** What the lists of all tabs share: the failures of a refresh and the place on the screen. */
@Composable
private fun <T : Any> ResultsGrid(
    paging: LazyPagingItems<T>,
    itemKey: (T) -> Any,
    emptyText: StringResource,
    mode: PhotoGridMode,
    isEdgeToEdge: Boolean = true,
    uiState: UiState,
    state: LazyStaggeredGridState,
    contentPadding: PaddingValues,
    obtainEvent: (UiEvent) -> Unit,
    itemContent: @Composable (T) -> Unit
) {
    PagingPhotoGrid(
        modifier = Modifier.fillMaxSize(),
        paging = paging,
        itemKey = itemKey,
        emptyText = stringResource(emptyText),
        refreshRetries = uiState.listRetries,
        onRefreshError = { list, error, hasItems ->
            obtainEvent(UiEvent.ListRefreshError(list, error, hasItems))
        },
        onRefreshRetried = { list -> obtainEvent(UiEvent.ListRefreshRetried(list)) },
        mode = mode,
        state = state,
        contentPadding = contentPadding,
        isEdgeToEdge = isEdgeToEdge,
        itemContent = itemContent
    )
}