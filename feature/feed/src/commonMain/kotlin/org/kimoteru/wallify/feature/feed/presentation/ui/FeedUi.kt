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
import org.kimoteru.wallify.core.designsystem.ui.glass.FloatingBarScreen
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
import org.kimoteru.wallify.feature.feed.presentation.ui.utils.FeedContent
import org.kimoteru.wallify.feature.feed.presentation.ui.utils.FeedFiltersLayer
import org.kimoteru.wallify.feature.feed.presentation.ui.utils.feedBackAction

/** What the feed screen shows and what the user can do on it. */
object FeedContract {
    /** What the search looks for; without a search text only the photos of the feed are shown. */
    enum class Tab(val label: StringResource) {
        Photos(Res.string.profile_tab_photos),
        Collections(Res.string.profile_tab_collections),
        Users(Res.string.feed_tab_users)
    }

    /** The search, its filters and the choices the screen draws. */
    @Immutable
    data class UiState(
        /** The text in the search field, not yet sent. */
        val queryInput: String = String.Empty,
        /** The sent search text; blank in the feed. */
        val query: String = String.Empty,
        /** The kinds of results to choose from. */
        val tabs: List<Tab> = Tab.entries,
        /** The kind of results on screen. */
        val selectedTab: Tab = Tab.Photos,
        /** The filters the search is made with. */
        val filters: SearchFilters = SearchFilters(),
        /** The filters chosen in the open sheet, not yet applied. */
        val draftFilters: SearchFilters = SearchFilters(),
        /** Whether the filters are open. */
        val isVisibleFilters: Boolean = false,
        /** The orientations offered in the filters. */
        val orientations: List<PhotoOrientationUi> = PhotoOrientationUi.entries,
        /** The colors offered in the filters and over the feed. */
        val colors: List<PhotoColorUi> = PhotoColorUi.entries,
        /** The orders offered in the filters. */
        val orders: List<SearchOrderUi> = SearchOrderUi.entries,
        /** The levels of content strictness offered in the filters. */
        val contentFilters: List<ContentFilterUi> = ContentFilterUi.entries,
        /** The picture quality of the lists chosen in the settings. */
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
        /** The shape of the photos. */
        val orientation: PhotoOrientation? = null,
        /** The dominant color of the photos. */
        val color: PhotoColor? = null,
        /** What comes first among the results. */
        val order: SearchOrder? = null,
        /** How strictly unsafe content is left out. */
        val contentFilter: ContentFilter? = null
    ) {
        /** How many filters are chosen, for the badge on their button. */
        val activeCount: Int
            get() = listOfNotNull(orientation, color, order, contentFilter).size
    }

    /** What the user does on the screen. */
    sealed interface UiEvent : BaseContract.UiEvent {
        /** The text of the search field has changed. */
        data class UpdateQuery(val query: String) : UiEvent

        /** The typed text is sent. */
        data object Search : UiEvent

        /** The search field is emptied. */
        data object ClearQuery : UiEvent

        /** Back from the results to the feed: the search and what was chosen for it are dropped. */
        data object CloseSearch : UiEvent

        /** Another kind of results is chosen. */
        data class SelectTab(val tab: Tab) : UiEvent

        /** The filters are opened. */
        data object ShowFilters : UiEvent

        /** The filters are closed without applying. */
        data object HideFilters : UiEvent

        /** A tap on an orientation chip: chooses it, or clears the choice when it is the chosen one. */
        data class ToggleOrientation(val orientation: PhotoOrientation) : UiEvent

        /** A tap on a color chip: chooses it, or clears the choice when it is the chosen one. */
        data class ToggleColor(val color: PhotoColor) : UiEvent

        /** An order of the results is chosen in the filters. */
        data class SelectOrder(val order: SearchOrder?) : UiEvent

        /** A strictness of the content is chosen in the filters. */
        data class SelectContentFilter(val contentFilter: ContentFilter?) : UiEvent

        /** Every choice in the filters is dropped. */
        data object ResetFilters : UiEvent

        /** The chosen filters are applied to the search. */
        data object ApplyFilters : UiEvent

        /** A photo is pressed. */
        data class OpenPhoto(val photoId: String) : UiEvent

        /** A collection is pressed. */
        data class OpenCollection(val collectionId: String) : UiEvent

        /** An author is pressed. */
        data class OpenUser(val username: String) : UiEvent

        /** A topic is pressed. */
        data class OpenTopic(val slug: String) : UiEvent

        /** A tap on a color tile over the feed: the search opens with photos of that color. */
        data class OpenColor(val color: PhotoColor) : UiEvent

        /** The refresh of a list on screen failed over shown photos, or its failure is over (`null`). */
        data class ListRefreshError(val listKey: Long, val error: ResponseError?, val hasItems: Boolean) : UiEvent

        /** The failed list repeated itself after "Try again". */
        data class ListRefreshRetried(val listKey: Long) : UiEvent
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

/** The feed and the search over it: the user looks through photos, searches them and filters what was found. */
@Composable
fun FeedUi(
    modifier: Modifier = Modifier,
    component: FeedComponent
) {
    val appColor = AppTheme.color

    val uiState = component.getUiState()
    val obtainEvent = component::obtainUiEvent
    val screenPadding = rememberScreenPadding()
    val closeSearch = { obtainEvent(UiEvent.CloseSearch) }
    val canCloseSearch = uiState.isSearching && !component.canNavigateBack
    PlatformBackHandler(enabled = canCloseSearch, onBack = closeSearch)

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
                onBack = feedBackAction(component, uiState.isSearching, closeSearch),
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

        FeedContent(uiState, component, gridState, contentPadding, obtainEvent)
    }

    FeedFiltersLayer(uiState = uiState, obtainEvent = obtainEvent)
}