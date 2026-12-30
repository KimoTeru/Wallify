package org.kimoteru.wallify.feature.feed.presentation.ui.utils

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.runtime.Composable
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.feature.feed.presentation.components.FeedComponent
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiEvent
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiState

/** What lies under the bar: the results while searching or over another screen, otherwise the feed. */
@Composable
internal fun FeedContent(
    uiState: UiState,
    component: FeedComponent,
    gridState: LazyStaggeredGridState,
    contentPadding: PaddingValues,
    obtainEvent: (UiEvent) -> Unit
) {
    val isResultsShown = uiState.isSearching || component.canNavigateBack

    if (isResultsShown) {
        FeedResults(
            selectedTab = uiState.selectedTab,
            component = component,
            place = ResultsPlace(uiState.listRetries, gridState, contentPadding, obtainEvent)
        )
    } else {
        FeedHome(
            uiState = uiState,
            component = component,
            state = gridState,
            contentPadding = contentPadding,
            obtainEvent = obtainEvent
        )
    }
}

/** What the back button of the bar does; `null` in the feed itself, where there is no button. */
internal fun feedBackAction(
    component: FeedComponent,
    isSearching: Boolean,
    closeSearch: () -> Unit
): (() -> Unit)? = when {
    component.canNavigateBack -> {
        { component.obtainBaseEvent(BaseContract.UiEvent.NavigateBack) }
    }
    isSearching -> closeSearch
    else -> null
}