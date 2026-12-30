package org.kimoteru.wallify.feature.topics.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.flowOf
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.FloatingBarScreen
import org.kimoteru.wallify.core.designsystem.ui.glass.scrolledPx
import org.kimoteru.wallify.core.designsystem.ui.glass.rememberScreenPadding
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
import org.kimoteru.wallify.feature.topics.presentation.ui.TopicsContract.UiState
import org.kimoteru.wallify.feature.topics.presentation.ui.utils.TopicsBar
import org.kimoteru.wallify.feature.topics.presentation.ui.utils.TopicsContent
import org.kimoteru.wallify.feature.topics.presentation.ui.utils.TopicsEffects

/** What the topics screen shows and what the user can do on it. */
object TopicsContract {

    /** Everything the screen draws besides the two lists. */
    @Immutable
    data class UiState(
        /** The chosen topic; `null` until the list of topics shows its first one. */
        val selectedSlug: String? = null,
        /** The orientation chips offered. */
        val orientations: List<PhotoOrientationUi> = PhotoOrientationUi.entries,
        /** Orientation of the shown photos; `null` shows all of them. */
        val orientation: PhotoOrientation? = null,
        /** The order chips offered. */
        val orders: List<PhotosOrderUi> = PhotosOrderUi.entries,
        /** The backend sorts by the date too when it is not told the order. */
        val order: PhotosOrder = PhotosOrder.Latest,
        /** Quality of the pictures of the cards, as chosen in the settings. */
        val listImageQuality: ImageQuality = UserSettings.Default.listImageQuality,
        /** Lists with a pressed "Try again" on a failed refresh, until they repeat ([UiEvent.ListRefreshError]). */
        val listRetries: Set<Long> = emptySet()
    ) : BaseContract.UiState

    /** Actions of the user and facts about the drawn lists. */
    sealed interface UiEvent : BaseContract.UiEvent {

        /** A tap on a topic chip, or a topic chosen on another screen. */
        data class SelectTopic(val slug: String) : UiEvent

        /** The list of topics shows its first topic; the logic picks it while no topic is chosen. */
        data class FirstTopicShown(val slug: String) : UiEvent

        /** A tap on an orientation chip: chooses it, or clears the choice when it is the chosen one. */
        data class ToggleOrientation(val orientation: PhotoOrientation) : UiEvent

        /** A tap on an order chip. */
        data class SelectOrder(val order: PhotosOrder) : UiEvent

        /** A tap on a card. */
        data class OpenPhoto(val photoId: String) : UiEvent

        /** The refresh of a list on screen failed over shown items, or its failure is over (`null`). */
        data class ListRefreshError(val listKey: Long, val error: ResponseError?, val hasItems: Boolean) : UiEvent

        /** The failed list repeated itself after "Try again". */
        data class ListRefreshRetried(val listKey: Long) : UiEvent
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

/** The topics screen: a row of topics and under it the photos of the chosen one with filters. */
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

    TopicsEffects(topics = topics, listRetries = uiState.listRetries, obtainEvent = obtainEvent)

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

        TopicsContent(
            uiState = uiState,
            topics = topics,
            photos = photos,
            gridState = gridState,
            contentPadding = contentPadding,
            obtainEvent = obtainEvent
        )
    }
}