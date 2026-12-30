package org.kimoteru.wallify.feature.topics.presentation.ui.utils

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.paging.compose.LazyPagingItems
import org.kimoteru.wallify.core.common.response.responseError
import org.kimoteru.wallify.core.designsystem.ui.layout.ErrorContentLayout
import org.kimoteru.wallify.core.designsystem.ui.paging.isRefreshing
import org.kimoteru.wallify.core.designsystem.ui.paging.refreshError
import org.kimoteru.wallify.core.designsystem.ui.photo.PhotoGridMode
import org.kimoteru.wallify.core.designsystem.ui.photo.PhotoGridShimmer
import org.kimoteru.wallify.core.model.topic.Topic
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.feature.topics.presentation.ui.TopicsContract.UiEvent
import org.kimoteru.wallify.feature.topics.presentation.ui.TopicsContract.UiState

/** What is under the bar: the failure or the placeholders while there are no topics, then the chosen topic. */
@Composable
internal fun TopicsContent(
    uiState: UiState,
    topics: LazyPagingItems<Topic>,
    photos: LazyPagingItems<PhotoCardUi>,
    gridState: LazyStaggeredGridState,
    contentPadding: PaddingValues,
    obtainEvent: (UiEvent) -> Unit
) {
    val hasNoTopics = topics.itemCount == 0
    val hasOnlyError = hasNoTopics && topics.refreshError != null
    val isFirstLoad = hasNoTopics && topics.isRefreshing

    when {
        hasOnlyError -> ErrorContentLayout(
            error = topics.refreshError?.responseError,
            onRetry = { topics.retry() }
        )

        isFirstLoad -> PhotoGridShimmer(
            mode = PhotoGridMode.Grid,
            contentPadding = contentPadding
        )

        else -> TopicGrid(
            modifier = Modifier.fillMaxSize(),
            uiState = uiState,
            description = topics.descriptionOf(uiState.selectedSlug),
            photos = photos,
            state = gridState,
            contentPadding = contentPadding,
            obtainEvent = obtainEvent
        )
    }
}