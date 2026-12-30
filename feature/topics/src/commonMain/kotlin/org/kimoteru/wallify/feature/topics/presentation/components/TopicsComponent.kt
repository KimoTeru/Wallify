package org.kimoteru.wallify.feature.topics.presentation.components

import androidx.paging.PagingData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.kimoteru.wallify.core.common.flow.mapDistinctBy
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.PhotosOrder
import org.kimoteru.wallify.core.model.topic.Topic
import org.kimoteru.wallify.core.presentation.base.BaseComponent
import org.kimoteru.wallify.core.presentation.base.BaseLogic
import org.kimoteru.wallify.core.presentation.base.BaseNavigationEvent
import org.kimoteru.wallify.core.presentation.paging.ListRetries
import org.kimoteru.wallify.core.presentation.paging.cachedCards
import org.kimoteru.wallify.core.presentation.paging.cachedForScreen
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.forQuality
import org.kimoteru.wallify.core.presentation.photo.toCardUi
import org.kimoteru.wallify.core.presentation.photo.toggled
import org.kimoteru.wallify.feature.topics.domain.TopicsScreenRepository
import org.kimoteru.wallify.feature.topics.presentation.ui.TopicsContract.UiEvent
import org.kimoteru.wallify.feature.topics.presentation.ui.TopicsContract.UiState
import org.koin.core.annotation.Factory

/** What the topics screen may ask of its component: the state, the two lists and a way to report actions. */
interface TopicsComponent : BaseComponent<UiState, UiEvent> {

    /** The topics of the row of chips. */
    val topics: Flow<PagingData<Topic>>

    /** The cards of the photos of the chosen topic with the chosen filters. */
    val photos: Flow<PagingData<PhotoCardUi>>
}

/** Topics as a row of choices and the photos of the chosen topic below; the screen picks the first topic itself. */
@Factory
class TopicsLogic(
    private val repository: TopicsScreenRepository
) : BaseLogic<UiState, UiEvent, TopicsNavigationEvent>() {

    override val uiState: StateFlow<UiState>
        field = MutableStateFlow(UiState())

    /** The lists with a pressed "Try again", until they repeat themselves. */
    private val listRetries = ListRetries(::withListRetry) { retries -> updateListRetries(retries) }

    /** The topics, kept for the life of the screen so that a return to it needs no new load. */
    val topics: Flow<PagingData<Topic>> = repository.topics.cachedForScreen(coroutineScope)

    /** A new list for every chosen topic and filter; empty until a topic is chosen. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val photos: Flow<PagingData<PhotoCardUi>> = uiState
        .mapDistinctBy { state -> Triple(state.selectedSlug, state.orientation, state.order) }
        .flatMapLatest { (slug, orientation, order) ->
            if (slug == null) {
                flowOf(PagingData.empty<Photo>())
            } else {
                repository.getTopicPhotosFlow(slug = slug, orientation = orientation, order = order)
            }
        }
        .cachedCards(
            scope = coroutineScope,
            quality = uiState.mapDistinctBy { state -> state.listImageQuality }
        ) { photo, quality ->
            photo.toCardUi(
                imageUrl = photo.urls.forQuality(quality),
                lowImageUrl = photo.urls.forQuality(ImageQuality.Low)
            )
        }

    override fun onCreate() {
        coroutineScope.launch {
            launch {
                repository.listImageQuality
                    .collect { quality -> updateListImageQuality(quality) }
            }
        }
    }

    override fun obtainUiEvent(event: UiEvent) {
        when (event) {
            is UiEvent.SelectTopic -> updateSelectedSlug(event.slug)
            is UiEvent.FirstTopicShown -> selectFirstTopic(event.slug)
            is UiEvent.ToggleOrientation -> toggleOrientation(event.orientation)
            is UiEvent.SelectOrder -> updateOrder(event.order)
            is UiEvent.OpenPhoto -> navigate(TopicsNavigationEvent.OpenPhoto(event.photoId))
            is UiEvent.ListRefreshError ->
                showListRefreshError(event.listKey, event.error, event.hasItems) { listRetries.add(event.listKey) }
            is UiEvent.ListRefreshRetried -> listRetries.remove(event.listKey)
        }
    }

    /** The screen opens on the first topic; a topic the user has chosen stays chosen when the list refreshes. */
    private fun selectFirstTopic(slug: String) {
        if (uiState.value.selectedSlug == null) updateSelectedSlug(slug)
    }

    /** The chosen orientation chip, tapped again, shows the photos of every orientation. */
    private fun toggleOrientation(orientation: PhotoOrientation) {
        uiState.update { it.copy(orientation = orientation.toggled(it.orientation)) }
    }

    /** Sorts the photos of the topic the way the tapped chip says. */
    private fun updateOrder(order: PhotosOrder) {
        uiState.update { it.copy(order = order) }
    }

    /** Chooses the topic whose photos are shown. */
    private fun updateSelectedSlug(slug: String?) {
        uiState.update { it.copy(selectedSlug = slug) }
    }

    /** Makes the cards take the pictures of the quality chosen in the settings. */
    private fun updateListImageQuality(quality: ImageQuality) {
        uiState.update { it.copy(listImageQuality = quality) }
    }

    /** Puts the lists that have to repeat themselves into the state. */
    private fun updateListRetries(retries: Set<Long>) {
        uiState.update { it.copy(listRetries = retries) }
    }
}

/** Where the topics screen asks to go. */
sealed interface TopicsNavigationEvent : BaseNavigationEvent {

    /** To the screen of the tapped photo. */
    data class OpenPhoto(val photoId: String) : TopicsNavigationEvent
}