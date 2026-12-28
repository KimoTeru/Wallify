package org.kimoteru.wallify.feature.feed.presentation.components

import androidx.paging.PagingData
import androidx.paging.filter
import androidx.paging.map
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.kimoteru.wallify.core.common.extensions.Empty
import org.kimoteru.wallify.core.common.flow.mapDistinctBy
import org.kimoteru.wallify.core.domain.repository.CollectionRepository
import org.kimoteru.wallify.core.domain.repository.PhotoRepository
import org.kimoteru.wallify.core.domain.repository.SearchRepository
import org.kimoteru.wallify.core.domain.repository.TopicRepository
import org.kimoteru.wallify.core.domain.usecase.invoke
import org.kimoteru.wallify.core.domain.usecase.settings.ObserveUserSettingsUseCase
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoColor
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.SearchPhotosQuery
import org.kimoteru.wallify.core.model.topic.TopicsOrder
import org.kimoteru.wallify.core.model.user.User
import org.kimoteru.wallify.core.presentation.base.BaseComponent
import org.kimoteru.wallify.core.presentation.base.BaseLogic
import org.kimoteru.wallify.core.presentation.base.BaseNavigationEvent
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.core.presentation.collection.toCardUi
import org.kimoteru.wallify.core.presentation.paging.cachedCards
import org.kimoteru.wallify.core.presentation.paging.cachedForScreen
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.UserCardUi
import org.kimoteru.wallify.core.presentation.photo.forQuality
import org.kimoteru.wallify.core.presentation.photo.forScreen
import org.kimoteru.wallify.core.presentation.photo.toCardUi
import org.kimoteru.wallify.core.presentation.topic.TopicCardUi
import org.kimoteru.wallify.core.presentation.topic.toCardUi
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.SearchFilters
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.Tab
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiEvent
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiState
import org.koin.core.annotation.Factory
import org.koin.core.annotation.InjectedParam

interface FeedComponent : BaseComponent<UiState, UiEvent> {
    /** Whether the screen was opened over another one (a search by a tag) and so has a back button. */
    val canNavigateBack: Boolean

    val photos: Flow<PagingData<PhotoCardUi>>
    val collections: Flow<PagingData<CollectionCardUi>>
    val users: Flow<PagingData<UserCardUi>>

    /** Tiles over the feed: the topics and the collections of the photo service. */
    val topics: Flow<PagingData<TopicCardUi>>
    val showcase: Flow<PagingData<CollectionCardUi>>
}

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
    private val photoRepository: PhotoRepository,
    topicRepository: TopicRepository,
    collectionRepository: CollectionRepository,
    private val searchRepository: SearchRepository,
    private val observeUserSettings: ObserveUserSettingsUseCase
) : BaseLogic<UiState, UiEvent, FeedNavigationEvent>() {

    override val uiState: StateFlow<UiState>
        field = MutableStateFlow(UiState(queryInput = initialQuery, query = initialQuery))

    private val query: Flow<String> = uiState.mapDistinctBy { state -> state.query }

    private val listImageQuality: Flow<ImageQuality> = uiState.mapDistinctBy { state -> state.listImageQuality }

    /**
     * The cards are built here, not in the Ui: the addresses for the quality, the color, the proportions and the
     * initials of the author.
     */
    val photos: Flow<PagingData<PhotoCardUi>> = uiState
        .mapDistinctBy { state -> SearchRequest(state.query, state.filters) }
        .flatMapLatest { request ->
            if (request.query.isBlank()) {
                photoRepository.getPhotosFlow()
            } else {
                searchRepository.searchPhotosFlow(request.toQuery())
            }
        }
        .cachedCards(coroutineScope, listImageQuality) { photo, quality -> photo.toCard(quality) }

    val collections: Flow<PagingData<CollectionCardUi>> = query
        .flatMapLatest { query ->
            if (query.isBlank()) {
                flowOf(PagingData.empty<PhotoCollection>())
            } else {
                searchRepository.searchCollectionsFlow(query)
            }
        }
        .cachedCards(coroutineScope, listImageQuality) { collection, quality -> collection.toCardUi(quality) }

    val users: Flow<PagingData<UserCardUi>> = query
        .flatMapLatest { query ->
            if (query.isBlank()) flowOf(PagingData.empty<User>()) else searchRepository.searchUsersFlow(query)
        }
        .map { users -> users.map { user -> user.toCardUi() } }
        .cachedForScreen(coroutineScope)

    // The same lists as on the tabs of the topics and the collections, so the database answers there after this.
    val topics: Flow<PagingData<TopicCardUi>> = topicRepository
        .getTopicsFlow(order = TopicsOrder.Featured)
        .map { paging -> paging.filter { topic -> !topic.isIllustration } }
        .cachedCards(coroutineScope, listImageQuality) { topic, quality -> topic.toCardUi(quality) }

    val showcase: Flow<PagingData<CollectionCardUi>> = collectionRepository.getCollectionsFlow()
        .cachedCards(coroutineScope, listImageQuality) { collection, quality -> collection.toCardUi(quality) }

    override fun onCreate() {
        coroutineScope.launch {
            observeUserSettings()
                .mapDistinctBy { settings -> settings.listImageQuality }
                .collect { quality -> updateListImageQuality(quality) }
        }
    }

    override fun obtainUiEvent(event: UiEvent) {
        when (event) {
            is UiEvent.ChangeQuery -> updateQueryInput(event.query)
            is UiEvent.Search -> updateQuery(uiState.value.queryInput.trim())
            is UiEvent.ClearQuery -> clearQuery()
            is UiEvent.CloseSearch -> closeSearch()
            is UiEvent.SelectTab -> updateSelectedTab(event.tab)
            is UiEvent.ShowFilters -> showFilters()
            is UiEvent.HideFilters -> updateIsFiltersVisible(false)
            is UiEvent.ToggleOrientation -> toggleOrientation(event.orientation)
            is UiEvent.ToggleColor -> toggleColor(event.color)
            is UiEvent.SelectOrder -> updateDraftFilters(uiState.value.draftFilters.copy(order = event.order))
            is UiEvent.SelectContentFilter -> updateDraftFilters(
                uiState.value.draftFilters.copy(contentFilter = event.contentFilter)
            )
            is UiEvent.ResetFilters -> updateDraftFilters(SearchFilters())
            is UiEvent.ApplyFilters -> updateFilters(uiState.value.draftFilters)
            is UiEvent.OpenPhoto -> navigate(FeedNavigationEvent.OpenPhoto(event.photoId))
            is UiEvent.OpenCollection -> navigate(FeedNavigationEvent.OpenCollection(event.collectionId))
            is UiEvent.OpenUser -> navigate(FeedNavigationEvent.OpenProfile(event.username))
            is UiEvent.OpenTopic -> navigate(FeedNavigationEvent.OpenTopic(event.slug))
            is UiEvent.OpenColor -> searchByColor(event.color)
            is UiEvent.ListRefreshError ->
                showListRefreshError(event.list, event.error, event.hasItems) { addListRetry(event.list) }
            is UiEvent.ListRefreshRetried -> removeListRetry(event.list)
        }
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

    /** The draft starts from the applied filters every time the sheet opens. */
    private fun showFilters() {
        uiState.update { it.copy(isFiltersVisible = true, draftFilters = it.filters) }
    }

    /** The chosen orientation chip, tapped again, leaves the orientation to the backend. */
    private fun toggleOrientation(orientation: PhotoOrientation) {
        val draftFilters = uiState.value.draftFilters
        val chosen = orientation.takeIf { it != draftFilters.orientation }
        updateDraftFilters(draftFilters.copy(orientation = chosen))
    }

    /** The chosen color chip, tapped again, leaves the color to the backend. */
    private fun toggleColor(color: PhotoColor) {
        val draftFilters = uiState.value.draftFilters
        val chosen = color.takeIf { it != draftFilters.color }
        updateDraftFilters(draftFilters.copy(color = chosen))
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

    private fun updateIsFiltersVisible(isVisible: Boolean) {
        uiState.update { it.copy(isFiltersVisible = isVisible) }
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

    /** "Try again" on a failed refresh of the list [list]: the list on screen repeats itself. */
    private fun addListRetry(list: Long) {
        uiState.update { it.copy(listRetries = withListRetry(it.listRetries, list)) }
    }

    private fun removeListRetry(list: Long) {
        uiState.update { it.copy(listRetries = it.listRetries - list) }
    }

    private fun Photo.toCard(quality: ImageQuality): PhotoCardUi = toCardUi(
        imageUrl = urls.forQuality(quality),
        lowImageUrl = urls.forQuality(ImageQuality.Low),
        largeImageUrl = urls.forScreen(ImageQuality.High)
    )

    private data class SearchRequest(
        val query: String,
        val filters: SearchFilters
    ) {
        fun toQuery() = SearchPhotosQuery(
            query = query,
            order = filters.order,
            contentFilter = filters.contentFilter,
            color = filters.color,
            orientation = filters.orientation
        )
    }
}

sealed interface FeedNavigationEvent : BaseNavigationEvent {
    data class OpenPhoto(val photoId: String) : FeedNavigationEvent
    data class OpenTopic(val slug: String) : FeedNavigationEvent
    data class OpenCollection(val collectionId: String) : FeedNavigationEvent
    data class OpenProfile(val username: String) : FeedNavigationEvent
}