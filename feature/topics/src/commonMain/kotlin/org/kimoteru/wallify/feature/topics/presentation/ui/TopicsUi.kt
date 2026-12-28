package org.kimoteru.wallify.feature.topics.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.flowOf
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.common.response.responseError
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.FloatingBarScreen
import org.kimoteru.wallify.core.designsystem.ui.glass.scrolledPx
import org.kimoteru.wallify.core.designsystem.ui.glass.rememberScreenPadding
import org.kimoteru.wallify.core.designsystem.ui.layout.ErrorContentLayout
import org.kimoteru.wallify.core.designsystem.ui.paging.RefreshErrorEffect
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

object TopicsContract {
    @Immutable
    data class UiState(
        val selectedSlug: String? = null,
        val orientations: List<PhotoOrientationUi> = PhotoOrientationUi.entries,
        /** Orientation of the shown photos; `null` shows all of them. */
        val orientation: PhotoOrientation? = null,
        val orders: List<PhotosOrderUi> = PhotosOrderUi.entries,
        /** The backend sorts by the date too when it is not told the order. */
        val order: PhotosOrder = PhotosOrder.Latest,
        val listImageQuality: ImageQuality = UserSettings.Default.listImageQuality,
        /** Lists with a pressed "Try again" on a failed refresh, until they repeat ([UiEvent.ListRefreshError]). */
        val listRetries: Set<Long> = emptySet()
    ) : BaseContract.UiState

    sealed interface UiEvent : BaseContract.UiEvent {
        data class SelectTopic(val slug: String) : UiEvent

        /** The list of topics shows its first topic; the logic picks it while no topic is chosen. */
        data class FirstTopicShown(val slug: String) : UiEvent

        /** A tap on an orientation chip: chooses it, or clears the choice when it is the chosen one. */
        data class ToggleOrientation(val orientation: PhotoOrientation) : UiEvent

        data class SelectOrder(val order: PhotosOrder) : UiEvent

        data class OpenPhoto(val photoId: String) : UiEvent

        /** The refresh of a list on screen failed over shown items, or its failure is over (`null`). */
        data class ListRefreshError(val list: Long, val error: ResponseError?, val hasItems: Boolean) : UiEvent

        /** The failed list repeated itself after "Try again". */
        data class ListRefreshRetried(val list: Long) : UiEvent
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

    // A list already on screen that failed to refresh stays, the failure goes to the snackbar with a repeat.
    RefreshErrorEffect(
        paging = topics,
        retryLists = uiState.listRetries,
        onChange = { list, error, hasItems -> obtainEvent(UiEvent.ListRefreshError(list, error, hasItems)) },
        onRetried = { list -> obtainEvent(UiEvent.ListRefreshRetried(list)) }
    )

    // `peek` reads one item without copying the list (`itemSnapshotList` copies all of it on every composition) and
    // without asking for the next page.
    val firstSlug = if (topics.itemCount > 0) topics.peek(0)?.slug else null

    LaunchedEffect(firstSlug) {
        firstSlug?.let { slug -> obtainEvent(UiEvent.FirstTopicShown(slug)) }
    }

    // The description comes with the list of topics, so it costs no request of its own.
    val selectedDescription = (0 until topics.itemCount)
        .firstNotNullOfOrNull { index -> topics.peek(index)?.takeIf { topic -> topic.slug == uiState.selectedSlug } }
        ?.description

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
        val contentPadding = PaddingValues(
            start = screenPadding.start,
            top = topPadding,
            end = screenPadding.end,
            bottom = screenPadding.bottom
        )

        when {
            topics.itemCount == 0 && topics.refreshError != null -> ErrorContentLayout(
                error = topics.refreshError?.responseError,
                onRetry = { topics.retry() }
            )

            topics.itemCount == 0 && topics.isRefreshing -> PhotoGridShimmer(
                mode = PhotoGridMode.Grid,
                contentPadding = contentPadding
            )

            else -> TopicGrid(
                modifier = Modifier.fillMaxSize(),
                uiState = uiState,
                description = selectedDescription,
                photos = photos,
                state = gridState,
                contentPadding = contentPadding,
                obtainEvent = obtainEvent
            )
        }
    }
}