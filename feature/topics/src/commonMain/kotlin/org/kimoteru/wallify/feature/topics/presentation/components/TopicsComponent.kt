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
import org.kimoteru.wallify.core.presentation.paging.cachedCards
import org.kimoteru.wallify.core.presentation.paging.cachedForScreen
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.toCardUi
import org.kimoteru.wallify.core.presentation.photo.toggled
import org.kimoteru.wallify.feature.topics.domain.TopicsScreenRepository
import org.kimoteru.wallify.feature.topics.presentation.ui.TopicsContract.UiEvent
import org.kimoteru.wallify.feature.topics.presentation.ui.TopicsContract.UiState
import org.koin.core.annotation.Factory

interface TopicsComponent : BaseComponent<UiState, UiEvent> {

    val topics: Flow<PagingData<Topic>>

    val photos: Flow<PagingData<PhotoCardUi>>
}

@Factory
class TopicsLogic(
    private val repository: TopicsScreenRepository
) : BaseLogic<UiState, UiEvent, TopicsNavigationEvent>() {

    override val uiState: StateFlow<UiState>
        field = MutableStateFlow(UiState())

    /** Kept for the life of the screen so that a return to it needs no new load. */
    val topics: Flow<PagingData<Topic>> = repository.topics.cachedForScreen(coroutineScope)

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
        ) { photo, quality -> photo.toCardUi(quality) }

    override fun onCreate() {
        coroutineScope.launch {
            launch {
                repository.listImageQuality.collect { quality ->
                    updateListImageQuality(quality)
                }
            }
        }
    }

    override fun obtainUiEvent(event: UiEvent) {
        when (event) {
            is UiEvent.SelectTopic -> updateSelectedSlug(event.slug)
            is UiEvent.FirstTopicShown -> selectFirstTopic(event.slug)
            is UiEvent.ToggleOrientation -> toggleOrientation(event.orientation)
            is UiEvent.SelectOrder -> updateOrder(event.order)
            is UiEvent.OpenPhoto -> navigate(TopicsNavigationEvent.OpenPhoto(event.card))
            is UiEvent.RefreshFailed ->
                coroutineScope.launch {
                    showErrorWithRetry(event.error) {
                        event.onRetry()
                    }
                }
        }
    }

    /** A topic the user has chosen stays chosen when the list refreshes. */
    private fun selectFirstTopic(slug: String) {
        if (uiState.value.selectedSlug == null) updateSelectedSlug(slug)
    }

    private fun toggleOrientation(orientation: PhotoOrientation) {
        uiState.update { it.copy(orientation = orientation.toggled(it.orientation)) }
    }

    private fun updateOrder(order: PhotosOrder) {
        uiState.update { it.copy(order = order) }
    }

    private fun updateSelectedSlug(slug: String?) {
        uiState.update { it.copy(selectedSlug = slug) }
    }

    private fun updateListImageQuality(quality: ImageQuality) {
        uiState.update { it.copy(listImageQuality = quality) }
    }
}

sealed interface TopicsNavigationEvent : BaseNavigationEvent {
    data class OpenPhoto(val card: PhotoCardUi) : TopicsNavigationEvent
}