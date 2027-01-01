package org.kimoteru.wallify.feature.topics.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOf
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.common.response.responseError
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.FloatingBarScreen
import org.kimoteru.wallify.core.designsystem.ui.glass.rememberScreenPadding
import org.kimoteru.wallify.core.designsystem.ui.glass.scrolledPx
import org.kimoteru.wallify.core.designsystem.ui.layout.ErrorContentLayout
import org.kimoteru.wallify.core.designsystem.ui.paging.isRefreshing
import org.kimoteru.wallify.core.designsystem.ui.paging.refreshError
import org.kimoteru.wallify.core.designsystem.ui.photo.PhotoGridMode
import org.kimoteru.wallify.core.designsystem.ui.photo.PhotoGridShimmer
import org.kimoteru.wallify.core.designsystem.ui.photo.rememberPhotoGridState
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.PhotosOrder
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.model.topic.Topic
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.PhotoOrientationUi
import org.kimoteru.wallify.core.presentation.photo.PhotosOrderUi
import org.kimoteru.wallify.feature.topics.presentation.components.TopicsComponent
import org.kimoteru.wallify.feature.topics.presentation.ui.TopicsContract.UiEvent
import org.kimoteru.wallify.feature.topics.presentation.ui.TopicsContract.UiState
import org.kimoteru.wallify.feature.topics.presentation.ui.utils.TopicGrid
import org.kimoteru.wallify.feature.topics.presentation.ui.utils.TopicsBar
import org.kimoteru.wallify.feature.topics.presentation.ui.utils.descriptionOf

object TopicsContract {

    @Immutable
    data class UiState(
        /** `null` until the list of topics shows its first one. */
        val selectedSlug: String? = null,
        val orientations: List<PhotoOrientationUi> = PhotoOrientationUi.entries,
        /** `null` shows the photos of every orientation. */
        val orientation: PhotoOrientation? = null,
        val orders: List<PhotosOrderUi> = PhotosOrderUi.entries,
        /** The backend sorts by the date too when it is not told the order. */
        val order: PhotosOrder = PhotosOrder.Latest,
        val listImageQuality: ImageQuality = UserSettings.Default.listImageQuality
    ) : BaseContract.UiState

    sealed interface UiEvent : BaseContract.UiEvent {
        /** Also sent for a topic chosen on another screen. */
        data class SelectTopic(val slug: String) : UiEvent
        data class FirstTopicShown(val slug: String) : UiEvent
        data class ToggleOrientation(val orientation: PhotoOrientation) : UiEvent
        data class SelectOrder(val order: PhotosOrder) : UiEvent
        data class OpenPhoto(val card: PhotoCardUi) : UiEvent

        /** The list keeps its old items; [onRetry] repeats the refresh. */
        data class RefreshFailed(val error: ResponseError, val onRetry: () -> Unit) : UiEvent
    }
}

@Preview
@Composable
fun PreviewTopicsUi() {
    AppTheme {
        TopicsUi(
            modifier = Modifier.background(AppTheme.color.basic.background),
            component = object : TopicsComponent {
                override val topics = flowOf(PagingData.empty<Topic>())
                override val photos = flowOf(PagingData.empty<PhotoCardUi>())

                @Composable
                override fun getUiState(): UiState = UiState()
            }
        )
    }
}

@Composable
fun TopicsUi(
    modifier: Modifier = Modifier,
    component: TopicsComponent
) {
    val uiState = component.getUiState()
    val obtainEvent = component::obtainUiEvent
    val topics = component.topics.collectAsLazyPagingItems()
    val photos = component.photos.collectAsLazyPagingItems()
    val screenPadding = rememberScreenPadding()

    listOf(topics, photos).forEach { paging ->
        val refreshError = paging.refreshError?.takeIf { paging.itemCount > 0 }
        LaunchedEffect(refreshError) {
            if (refreshError != null) {
                obtainEvent(UiEvent.RefreshFailed(refreshError.responseError, paging::retry))
            }
        }
    }

    // `peek` reads one item without copying the list (`itemSnapshotList` copies all of it) and without asking for the
    // next page.
    LaunchedEffect(topics) {
        snapshotFlow { if (topics.itemCount > 0) topics.peek(0)?.slug else null }
            .filterNotNull()
            .collect { slug ->
                obtainEvent(UiEvent.FirstTopicShown(slug))
            }
    }

    // Another topic or filter is another list: it opens at the top, not at the place where the previous one was left.
    val gridState = rememberPhotoGridState(uiState.selectedSlug, uiState.orientation, uiState.order)

    FloatingBarScreen(
        modifier = modifier,
        scrolledPx = { gridState.scrolledPx() },
        isBarPinned = false,
        bar = {
            TopicsBar(
                topics = topics,
                selectedSlug = uiState.selectedSlug,
                screenPadding = screenPadding,
                obtainEvent = obtainEvent
            )
        }
    ) { topPadding ->
        val hasNoTopics = topics.itemCount == 0
        val topicsError = topics.refreshError?.takeIf { hasNoTopics }
        val contentPadding = PaddingValues(
            start = screenPadding.start,
            top = topPadding,
            end = screenPadding.end,
            bottom = screenPadding.bottom
        )

        when {
            topicsError != null -> ErrorContentLayout(error = topicsError.responseError, onRetry = { topics.retry() })

            hasNoTopics && topics.isRefreshing -> PhotoGridShimmer(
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
}