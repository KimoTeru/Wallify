package org.kimoteru.wallify.feature.feed.presentation.components

import androidx.paging.PagingData
import androidx.paging.map
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.kimoteru.wallify.core.common.extensions.Empty
import org.kimoteru.wallify.core.common.flow.mapDistinctBy
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.PhotoColor
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.SearchPhotosQuery
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.core.presentation.base.BaseLogic
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.core.presentation.collection.toCardUi
import org.kimoteru.wallify.core.presentation.paging.cachedCards
import org.kimoteru.wallify.core.presentation.paging.cachedForScreen
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.UserCardUi
import org.kimoteru.wallify.core.presentation.photo.forScreen
import org.kimoteru.wallify.core.presentation.photo.toCardUi
import org.kimoteru.wallify.core.presentation.photo.toggled
import org.kimoteru.wallify.core.presentation.topic.TopicCardUi
import org.kimoteru.wallify.core.presentation.topic.toCardUi
import org.kimoteru.wallify.feature.feed.domain.FeedScreenRepository
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedArgs
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.SearchFilters
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.Tab
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiEvent
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiState
import org.koin.core.annotation.Factory
import org.koin.core.annotation.InjectedParam

/** The search needs a text, so the color tiles look for this one in their color. */
private const val COLOR_QUERY = "wallpaper"

/**
 * Nothing is asked for before the screen shows it. The filters are for photos only and need a search text: without it
 * the backend has nothing to filter.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Factory
class FeedLogic(
    @InjectedParam private val args: FeedArgs,
    private val repository: FeedScreenRepository
) : BaseLogic<UiState, UiEvent, FeedNavigationEvent>() {

    override val uiState: StateFlow<UiState>
        field = MutableStateFlow(UiState(queryInput = args.initialQuery, query = args.initialQuery))

    /** So that the lists restart only when the submitted text changes. */
    private val query: Flow<String> = uiState.mapDistinctBy { state -> state.query }

    private val listImageQuality: Flow<ImageQuality> = uiState.mapDistinctBy { state -> state.listImageQuality }

    /** The cards are built here, not in the Ui. */
    val photos: Flow<PagingData<PhotoCardUi>> = uiState
        .mapDistinctBy { state -> state.filters.toQuery(state.query) }
        .flatMapLatest { request -> repository.getPhotosFlow(request) }
        .cachedCards(coroutineScope, listImageQuality) { photo, quality ->
            photo.toCardUi(quality, largeImageUrl = photo.urls.forScreen(ImageQuality.High))
        }

    val collections: Flow<PagingData<CollectionCardUi>> = query
        .flatMapLatest { query -> repository.getCollectionsFlow(query) }
        .cachedCards(coroutineScope, listImageQuality) { collection, quality -> collection.toCardUi(quality) }

    val users: Flow<PagingData<UserCardUi>> = query
        .flatMapLatest { query -> repository.getUsersFlow(query) }
        .map { users -> users.map { user -> user.toCardUi() } }
        .cachedForScreen(coroutineScope)

    val topics: Flow<PagingData<TopicCardUi>> = repository.featuredTopics
        .cachedCards(coroutineScope, listImageQuality) { topic, quality -> topic.toCardUi(quality) }

    val showcase: Flow<PagingData<CollectionCardUi>> = repository.showcaseCollections
        .cachedCards(coroutineScope, listImageQuality) { collection, quality -> collection.toCardUi(quality) }

    override fun onCreate() {
        coroutineScope.launch {
            repository.listImageQuality.collect { quality ->
                updateListImageQuality(quality)
            }
        }
    }

    override fun obtainUiEvent(event: UiEvent) {
        when (event) {
            is UiEvent.UpdateQuery -> updateQueryInput(event.query)
            is UiEvent.Search -> updateQuery(uiState.value.queryInput.trim())
            is UiEvent.ClearQuery -> clearQuery()
            is UiEvent.SelectTab -> updateSelectedTab(event.tab)
            is UiEvent.ShowFilters -> showFilters()
            is UiEvent.HideFilters -> updateIsVisibleFilters(false)
            is UiEvent.ToggleOrientation -> toggleOrientation(event.orientation)
            is UiEvent.ToggleColor -> toggleColor(event.color)
            is UiEvent.SelectOrder -> selectOrder(event)
            is UiEvent.SelectContentFilter -> selectContentFilter(event)
            is UiEvent.ResetFilters -> updateDraftFilters(SearchFilters())
            is UiEvent.ApplyFilters -> updateFilters(uiState.value.draftFilters)
            is UiEvent.OpenPhoto -> navigate(FeedNavigationEvent.OpenPhoto(event.card))
            is UiEvent.OpenCollection -> navigate(FeedNavigationEvent.OpenCollection(event.collectionId))
            is UiEvent.OpenUser -> navigate(FeedNavigationEvent.OpenProfile(event.username))
            is UiEvent.OpenCollections -> navigate(FeedNavigationEvent.OpenCollections)
            is UiEvent.OpenTopic -> navigate(FeedNavigationEvent.OpenTopic(event.slug))
            is UiEvent.ToggleTopics -> updateIsTopicsExpanded(!uiState.value.isTopicsExpanded)
            is UiEvent.OpenColor -> searchByColor(event.color)
            is UiEvent.RefreshFailed -> showRefreshFailure(event)
        }
    }

    /** A search of the feed closes in place; the one opened with a query lies over another screen and is left whole. */
    override fun obtainBaseEvent(baseEvent: BaseContract.UiEvent) {
        val isSearchOfFeed = args.initialQuery.isEmpty() && uiState.value.isSearching

        when (baseEvent) {
            is BaseContract.UiEvent.NavigateBack -> if (isSearchOfFeed) closeSearch() else navigateBack()
        }
    }

    private fun showRefreshFailure(event: UiEvent.RefreshFailed) {
        coroutineScope.launch {
            showErrorWithRetry(event.error) {
                event.onRetry()
            }
        }
    }

    private fun selectOrder(event: UiEvent.SelectOrder) {
        updateDraftFilters(uiState.value.draftFilters.copy(order = event.order))
    }

    private fun selectContentFilter(event: UiEvent.SelectContentFilter) {
        updateDraftFilters(uiState.value.draftFilters.copy(contentFilter = event.contentFilter))
    }

    /** The other filters were chosen for another search and are dropped. */
    private fun searchByColor(color: PhotoColor) {
        uiState.update {
            it.copy(queryInput = COLOR_QUERY, query = COLOR_QUERY, filters = SearchFilters(color = color))
        }
    }

    /** Without a search text there is only the feed, so the next search starts from the photos too. */
    private fun clearQuery() {
        uiState.update { it.copy(queryInput = String.Empty, query = String.Empty, selectedTab = Tab.Photos) }
    }

    private fun closeSearch() {
        clearQuery()
        updateFilters(SearchFilters())
    }

    /** The draft starts from the applied filters every time. */
    private fun showFilters() {
        uiState.update { it.copy(isVisibleFilters = true, draftFilters = it.filters) }
    }

    private fun toggleOrientation(orientation: PhotoOrientation) {
        val draftFilters = uiState.value.draftFilters
        updateDraftFilters(draftFilters.copy(orientation = orientation.toggled(draftFilters.orientation)))
    }

    private fun toggleColor(color: PhotoColor) {
        val draftFilters = uiState.value.draftFilters
        updateDraftFilters(draftFilters.copy(color = color.takeIf { it != draftFilters.color }))
    }

    private fun updateQueryInput(queryInput: String) {
        uiState.update { it.copy(queryInput = queryInput) }
    }

    private fun updateQuery(query: String) {
        uiState.update { it.copy(query = query) }
    }

    private fun updateSelectedTab(tab: Tab) {
        uiState.update { it.copy(selectedTab = tab) }
    }

    private fun updateIsTopicsExpanded(isExpanded: Boolean) {
        uiState.update { it.copy(isTopicsExpanded = isExpanded) }
    }

    private fun updateIsVisibleFilters(isVisible: Boolean) {
        uiState.update { it.copy(isVisibleFilters = isVisible) }
    }

    private fun updateDraftFilters(draftFilters: SearchFilters) {
        uiState.update { it.copy(draftFilters = draftFilters) }
    }

    private fun updateFilters(filters: SearchFilters) {
        uiState.update { it.copy(filters = filters) }
    }

    private fun updateListImageQuality(quality: ImageQuality) {
        uiState.update { it.copy(listImageQuality = quality) }
    }

    private fun SearchFilters.toQuery(query: String) = SearchPhotosQuery(
        query = query,
        order = order,
        contentFilter = contentFilter,
        color = color,
        orientation = orientation
    )
}