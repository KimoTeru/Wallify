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
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoColor
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.SearchPhotosQuery
import org.kimoteru.wallify.core.presentation.base.BaseLogic
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.core.presentation.collection.toCardUi
import org.kimoteru.wallify.core.presentation.paging.ListRetries
import org.kimoteru.wallify.core.presentation.paging.cachedCards
import org.kimoteru.wallify.core.presentation.paging.cachedForScreen
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.UserCardUi
import org.kimoteru.wallify.core.presentation.photo.forQuality
import org.kimoteru.wallify.core.presentation.photo.forScreen
import org.kimoteru.wallify.core.presentation.photo.toCardUi
import org.kimoteru.wallify.core.presentation.photo.toggled
import org.kimoteru.wallify.core.presentation.topic.TopicCardUi
import org.kimoteru.wallify.core.presentation.topic.toCardUi
import org.kimoteru.wallify.feature.feed.domain.FeedScreenRepository
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.SearchFilters
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.Tab
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiEvent
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiState
import org.koin.core.annotation.Factory
import org.koin.core.annotation.InjectedParam

/** The search needs a text, so the color tiles look for this one in their color. */
private const val COLOR_QUERY = "wallpaper"

/**
 * The editorial feed with the topics and the collections of the photo service over it, or the search results once a
 * search text is submitted. Nothing is asked for before the screen shows it. The screen of a tag opens with its text
 * already submitted ([initialQuery], empty in the feed). The results are photos, collections and authors, each a list
 * of its own that is loaded once its tab is shown. The filters are for photos only: they are chosen in a draft and
 * reach the search only when applied; without a search text the backend has nothing to filter, so the feed stays the
 * same.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Factory
class FeedLogic(
    @InjectedParam private val initialQuery: String,
    private val repository: FeedScreenRepository
) : BaseLogic<UiState, UiEvent, FeedNavigationEvent>() {

    override val uiState: StateFlow<UiState>
        field = MutableStateFlow(UiState(queryInput = initialQuery, query = initialQuery))

    /** The lists with a pressed "Try again", until they repeat themselves. */
    private val listRetries = ListRetries(::withListRetry) { retries -> updateListRetries(retries) }

    /** The submitted search text, so that the lists restart only when it changes. */
    private val query: Flow<String> = uiState.mapDistinctBy { state -> state.query }

    /** The quality the cards of the lists are built with. */
    private val listImageQuality: Flow<ImageQuality> = uiState.mapDistinctBy { state -> state.listImageQuality }

    /**
     * The cards of the feed or of the found photos. They are built here, not in the Ui: the addresses for the quality,
     * the color, the proportions and the initials of the author.
     */
    val photos: Flow<PagingData<PhotoCardUi>> = uiState
        .mapDistinctBy { state -> state.filters.toQuery(state.query) }
        .flatMapLatest { request -> repository.getPhotosFlow(request) }
        .cachedCards(coroutineScope, listImageQuality) { photo, quality -> photo.toCard(quality) }

    /** The cards of the found collections. */
    val collections: Flow<PagingData<CollectionCardUi>> = query
        .flatMapLatest { query -> repository.getCollectionsFlow(query) }
        .cachedCards(coroutineScope, listImageQuality) { collection, quality -> collection.toCardUi(quality) }

    /** The cards of the found authors. */
    val users: Flow<PagingData<UserCardUi>> = query
        .flatMapLatest { query -> repository.getUsersFlow(query) }
        .map { users -> users.map { user -> user.toCardUi() } }
        .cachedForScreen(coroutineScope)

    /** The tiles of the topics over the feed. */
    val topics: Flow<PagingData<TopicCardUi>> = repository.featuredTopics
        .cachedCards(coroutineScope, listImageQuality) { topic, quality -> topic.toCardUi(quality) }

    /** The tiles of the collections of the photo service over the feed. */
    val showcase: Flow<PagingData<CollectionCardUi>> = repository.showcaseCollections
        .cachedCards(coroutineScope, listImageQuality) { collection, quality -> collection.toCardUi(quality) }

    override fun onCreate() {
        coroutineScope.launch {
            repository.listImageQuality.collect { quality -> updateListImageQuality(quality) }
        }
    }

    override fun obtainUiEvent(event: UiEvent) {
        when (event) {
            is UiEvent.UpdateQuery -> updateQueryInput(event.query)
            is UiEvent.Search -> updateQuery(uiState.value.queryInput.trim())
            is UiEvent.ClearQuery -> clearQuery()
            is UiEvent.CloseSearch -> closeSearch()
            is UiEvent.SelectTab -> updateSelectedTab(event.tab)
            is UiEvent.ShowFilters -> showFilters()
            is UiEvent.HideFilters -> updateIsVisibleFilters(false)
            is UiEvent.ToggleOrientation -> toggleOrientation(event.orientation)
            is UiEvent.ToggleColor -> toggleColor(event.color)
            is UiEvent.SelectOrder -> selectOrder(event)
            is UiEvent.SelectContentFilter -> selectContentFilter(event)
            is UiEvent.ResetFilters -> updateDraftFilters(SearchFilters())
            is UiEvent.ApplyFilters -> updateFilters(uiState.value.draftFilters)
            is UiEvent.OpenPhoto -> navigate(FeedNavigationEvent.OpenPhoto(event.photoId))
            is UiEvent.OpenCollection -> navigate(FeedNavigationEvent.OpenCollection(event.collectionId))
            is UiEvent.OpenUser -> navigate(FeedNavigationEvent.OpenProfile(event.username))
            is UiEvent.OpenTopic -> navigate(FeedNavigationEvent.OpenTopic(event.slug))
            is UiEvent.OpenColor -> searchByColor(event.color)
            is UiEvent.ListRefreshError -> showRefreshError(event)
            is UiEvent.ListRefreshRetried -> listRetries.remove(event.listKey)
        }
    }

    /** Puts the chosen order into the draft of the filters. */
    private fun selectOrder(event: UiEvent.SelectOrder) {
        updateDraftFilters(uiState.value.draftFilters.copy(order = event.order))
    }

    /** Puts the chosen strictness of the content into the draft of the filters. */
    private fun selectContentFilter(event: UiEvent.SelectContentFilter) {
        updateDraftFilters(uiState.value.draftFilters.copy(contentFilter = event.contentFilter))
    }

    /** Tells the user that the refresh of a list on screen has failed, with a button to try again. */
    private fun showRefreshError(event: UiEvent.ListRefreshError) {
        showListRefreshError(event.listKey, event.error, event.hasItems) { listRetries.add(event.listKey) }
    }

    /** Opens the search in [color]; the other filters were chosen for another search and are dropped. */
    private fun searchByColor(color: PhotoColor) {
        uiState.update {
            it.copy(queryInput = COLOR_QUERY, query = COLOR_QUERY, filters = SearchFilters(color = color))
        }
    }

    /** Returns to the feed; without a search text there is only it, so the next search starts from the photos too. */
    private fun clearQuery() {
        uiState.update { it.copy(queryInput = String.Empty, query = String.Empty, selectedTab = Tab.Photos) }
    }

    /** Leaves the results together with everything that was chosen for them. */
    private fun closeSearch() {
        clearQuery()
        updateFilters(SearchFilters())
    }

    /** Opens the filters; the draft starts from the applied ones every time. */
    private fun showFilters() {
        uiState.update { it.copy(isVisibleFilters = true, draftFilters = it.filters) }
    }

    /** Chooses the orientation; the chosen one, tapped again, leaves it to the backend. */
    private fun toggleOrientation(orientation: PhotoOrientation) {
        val draftFilters = uiState.value.draftFilters
        updateDraftFilters(draftFilters.copy(orientation = orientation.toggled(draftFilters.orientation)))
    }

    /** Chooses the color; the chosen one, tapped again, leaves it to the backend. */
    private fun toggleColor(color: PhotoColor) {
        val draftFilters = uiState.value.draftFilters
        val chosen = color.takeIf { it != draftFilters.color }
        updateDraftFilters(draftFilters.copy(color = chosen))
    }

    /** Keeps the text of the search field while it is typed. */
    private fun updateQueryInput(queryInput: String) {
        uiState.update { it.copy(queryInput = queryInput) }
    }

    /** Submits the search text, which restarts the lists of the results. */
    private fun updateQuery(query: String) {
        uiState.update { it.copy(query = query) }
    }

    /** Shows the list of another kind of results. */
    private fun updateSelectedTab(tab: Tab) {
        uiState.update { it.copy(selectedTab = tab) }
    }

    /** Opens or closes the filters. */
    private fun updateIsVisibleFilters(isVisible: Boolean) {
        uiState.update { it.copy(isVisibleFilters = isVisible) }
    }

    /** Keeps what is chosen in the filters before it is applied. */
    private fun updateDraftFilters(draftFilters: SearchFilters) {
        uiState.update { it.copy(draftFilters = draftFilters) }
    }

    /** Applies the filters to the search. */
    private fun updateFilters(filters: SearchFilters) {
        uiState.update { it.copy(filters = filters) }
    }

    /** Follows the picture quality chosen in the settings. */
    private fun updateListImageQuality(quality: ImageQuality) {
        uiState.update { it.copy(listImageQuality = quality) }
    }

    /** Puts the lists that have to repeat themselves into the state. */
    private fun updateListRetries(retries: Set<Long>) {
        uiState.update { it.copy(listRetries = retries) }
    }

    /** The card of a photo with its addresses for the grid, the placeholder and the full screen. */
    private fun Photo.toCard(quality: ImageQuality): PhotoCardUi = toCardUi(
        imageUrl = urls.forQuality(quality),
        lowImageUrl = urls.forQuality(ImageQuality.Low),
        largeImageUrl = urls.forScreen(ImageQuality.High)
    )

    /** The search for [query] with these filters; what tells one list of photos from another. */
    private fun SearchFilters.toQuery(query: String) = SearchPhotosQuery(
        query = query,
        order = order,
        contentFilter = contentFilter,
        color = color,
        orientation = orientation
    )
}