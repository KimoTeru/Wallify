package org.kimoteru.wallify.feature.feed.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.paging.PagingData
import kotlinx.coroutines.flow.flowOf
import org.jetbrains.compose.resources.StringResource
import org.kimoteru.wallify.core.common.extensions.Empty
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.adaptive.WindowType
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberWindowType
import org.kimoteru.wallify.core.designsystem.ui.glass.FloatingBarScreen
import org.kimoteru.wallify.core.designsystem.ui.glass.ScreenOverlay
import org.kimoteru.wallify.core.designsystem.ui.glass.rememberScreenPadding
import org.kimoteru.wallify.core.designsystem.ui.glass.scrolledPx
import org.kimoteru.wallify.core.designsystem.ui.photo.rememberPhotoGridState
import org.kimoteru.wallify.core.model.photo.ContentFilter
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.PhotoColor
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.SearchOrder
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.core.presentation.photo.ContentFilterUi
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.PhotoColorUi
import org.kimoteru.wallify.core.presentation.photo.PhotoOrientationUi
import org.kimoteru.wallify.core.presentation.photo.SearchOrderUi
import org.kimoteru.wallify.core.presentation.photo.UserCardUi
import org.kimoteru.wallify.core.presentation.topic.TopicCardUi
import org.kimoteru.wallify.core.presentation.ui.PlatformBackHandler
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.feed_tab_users
import org.kimoteru.wallify.core.resources.generated.resources.profile_tab_collections
import org.kimoteru.wallify.core.resources.generated.resources.profile_tab_photos
import org.kimoteru.wallify.feature.feed.presentation.components.FeedComponent
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiEvent
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiState
import org.kimoteru.wallify.feature.feed.presentation.ui.utils.FeedBar
import org.kimoteru.wallify.feature.feed.presentation.ui.utils.FeedFiltersOverlay
import org.kimoteru.wallify.feature.feed.presentation.ui.utils.FeedHome
import org.kimoteru.wallify.feature.feed.presentation.ui.utils.FeedResults

object FeedContract {
    /** What the search looks for; without a search text only the photos of the feed are shown. */
    enum class Tab(val label: StringResource) {
        Photos(Res.string.profile_tab_photos),
        Collections(Res.string.profile_tab_collections),
        Users(Res.string.feed_tab_users)
    }

    @Immutable
    data class UiState(
        val queryInput: String = String.Empty,
        val query: String = String.Empty,
        val tabs: List<Tab> = Tab.entries,
        val selectedTab: Tab = Tab.Photos,
        val filters: SearchFilters = SearchFilters(),
        val draftFilters: SearchFilters = SearchFilters(),
        val isFiltersVisible: Boolean = false,
        val orientations: List<PhotoOrientationUi> = PhotoOrientationUi.entries,
        val colors: List<PhotoColorUi> = PhotoColorUi.entries,
        val orders: List<SearchOrderUi> = SearchOrderUi.entries,
        val contentFilters: List<ContentFilterUi> = ContentFilterUi.entries,
        val listImageQuality: ImageQuality = UserSettings.Default.listImageQuality,
        /** Lists with a pressed "Try again" on a failed refresh, until they repeat ([UiEvent.ListRefreshError]). */
        val listRetries: Set<Long> = emptySet()
    ) : BaseContract.UiState {

        /** A search text is submitted, so its results are shown instead of the feed. */
        val isSearching: Boolean
            get() = query.isNotBlank()
    }

    /** Search filters; `null` leaves the value to the backend default. */
    @Immutable
    data class SearchFilters(
        val orientation: PhotoOrientation? = null,
        val color: PhotoColor? = null,
        val order: SearchOrder? = null,
        val contentFilter: ContentFilter? = null
    ) {
        val activeCount: Int
            get() = listOfNotNull(orientation, color, order, contentFilter).size
    }

    sealed interface UiEvent : BaseContract.UiEvent {
        data class ChangeQuery(val query: String) : UiEvent
        data object Search : UiEvent
        data object ClearQuery : UiEvent

        /** Back from the results to the feed: the search and what was chosen for it are dropped. */
        data object CloseSearch : UiEvent
        data class SelectTab(val tab: Tab) : UiEvent
        data object ShowFilters : UiEvent
        data object HideFilters : UiEvent

        /** A tap on an orientation chip: chooses it, or clears the choice when it is the chosen one. */
        data class ToggleOrientation(val orientation: PhotoOrientation) : UiEvent

        /** A tap on a color chip: chooses it, or clears the choice when it is the chosen one. */
        data class ToggleColor(val color: PhotoColor) : UiEvent

        data class SelectOrder(val order: SearchOrder?) : UiEvent
        data class SelectContentFilter(val contentFilter: ContentFilter?) : UiEvent
        data object ResetFilters : UiEvent
        data object ApplyFilters : UiEvent
        data class OpenPhoto(val photoId: String) : UiEvent
        data class OpenCollection(val collectionId: String) : UiEvent
        data class OpenUser(val username: String) : UiEvent
        data class OpenTopic(val slug: String) : UiEvent

        /** A tap on a color tile over the feed: the search opens with photos of that color. */
        data class OpenColor(val color: PhotoColor) : UiEvent

        /** The refresh of a list on screen failed over shown photos, or its failure is over (`null`). */
        data class ListRefreshError(val list: Long, val error: ResponseError?, val hasItems: Boolean) : UiEvent

        /** The failed list repeated itself after "Try again". */
        data class ListRefreshRetried(val list: Long) : UiEvent
    }
}

@Preview
@Composable
fun PreviewFeedUi() {
    AppTheme {
        FeedUi(
            modifier = Modifier.background(AppTheme.color.basic.background),
            component = object : FeedComponent {
                override val canNavigateBack = false
                override val photos = flowOf(PagingData.empty<PhotoCardUi>())
                override val collections = flowOf(PagingData.empty<CollectionCardUi>())
                override val users = flowOf(PagingData.empty<UserCardUi>())
                override val topics = flowOf(PagingData.empty<TopicCardUi>())
                override val showcase = flowOf(PagingData.empty<CollectionCardUi>())

                @Composable
                override fun getUiState(): UiState = UiState()
            }
        )
    }
}

@Composable
fun FeedUi(
    modifier: Modifier = Modifier,
    component: FeedComponent
) {
    val appColor = AppTheme.color

    val uiState = component.getUiState()
    val obtainEvent = component::obtainUiEvent
    val screenPadding = rememberScreenPadding()
    val isSheet = rememberWindowType() == WindowType.Compact
    val closeSearch = { obtainEvent(UiEvent.CloseSearch) }
    PlatformBackHandler(enabled = uiState.isSearching && !component.canNavigateBack, onBack = closeSearch)

    // Another search is another list: it opens at the top, not at the place where the previous one was left.
    val gridState = rememberPhotoGridState(uiState.query, uiState.filters, uiState.selectedTab)

    FloatingBarScreen(
        modifier = modifier.background(appColor.basic.background),
        scrolledPx = { gridState.scrolledPx() },
        isBarPinned = true,
        bar = {
            FeedBar(
                uiState = uiState,
                screenPadding = screenPadding,
                isCentered = !component.canNavigateBack,
                onBack = when {
                    component.canNavigateBack -> {
                        { component.obtainBaseEvent(BaseContract.UiEvent.NavigateBack) }
                    }
                    uiState.isSearching -> closeSearch
                    else -> null
                },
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

        if (uiState.isSearching || component.canNavigateBack) {
            FeedResults(
                uiState = uiState,
                component = component,
                state = gridState,
                contentPadding = contentPadding,
                obtainEvent = obtainEvent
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

    if (uiState.isFiltersVisible) {
        ScreenOverlay {
            FeedFiltersOverlay(
                isSheet = isSheet,
                uiState = uiState,
                obtainEvent = obtainEvent
            )
        }
    }
}