package org.kimoteru.wallify.feature.random.presentation.components

import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.kimoteru.wallify.core.common.functional.runIfOrNull
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.common.response.handleResponse
import org.kimoteru.wallify.core.model.photo.ContentFilter
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.RandomPhotoQuery
import org.kimoteru.wallify.core.presentation.base.BaseComponent
import org.kimoteru.wallify.core.presentation.base.BaseLogic
import org.kimoteru.wallify.core.presentation.base.BaseNavigationEvent
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.forQuality
import org.kimoteru.wallify.core.presentation.photo.toCardUi
import org.kimoteru.wallify.core.presentation.photo.toggled
import org.kimoteru.wallify.feature.random.domain.RandomScreenRepository
import org.kimoteru.wallify.feature.random.presentation.ui.RandomContract.UiEvent
import org.kimoteru.wallify.feature.random.presentation.ui.RandomContract.UiState
import org.koin.core.annotation.Factory

interface RandomComponent : BaseComponent<UiState, UiEvent>

/**
 * Opening the screen shows the set saved a few minutes ago; the shuffle button (and the retry after a failure) always
 * asks for a new one. Each choice of the filters has its own saved set.
 */
@Factory
class RandomLogic(
    private val repository: RandomScreenRepository
) : BaseLogic<UiState, UiEvent, RandomNavigationEvent>() {

    private var loadJob: Job? = null

    private val loadedPhotos = MutableStateFlow<List<Photo>>(emptyList())

    override val uiState: StateFlow<UiState>
        field = MutableStateFlow(UiState())

    override fun onCreate() {
        coroutineScope.launch {
            launch {
                combine(loadedPhotos, repository.listImageQuality) { photos, quality ->
                    photos.map { photo ->
                        photo.toCardUi(
                            imageUrl = photo.urls.forQuality(quality),
                            lowImageUrl = photo.urls.forQuality(ImageQuality.Low)
                        )
                    }
                }.collect { cards -> updatePhotos(cards) }
            }
        }

        load(forceRefresh = false)
    }

    override fun obtainUiEvent(event: UiEvent) {
        when (event) {
            is UiEvent.Shuffle -> load(forceRefresh = true)
            is UiEvent.ToggleOrientation -> toggleOrientation(event.orientation)
            is UiEvent.ToggleStrictContent -> toggleStrictContent()
            is UiEvent.OpenPhoto -> navigate(RandomNavigationEvent.OpenPhoto(event.photoId))
        }
    }

    private fun toggleOrientation(orientation: PhotoOrientation) {
        uiState.update { it.copy(orientation = orientation.toggled(it.orientation)) }
        loadFiltered()
    }

    private fun toggleStrictContent() {
        uiState.update { it.copy(isStrictContent = !it.isStrictContent) }
        loadFiltered()
    }

    /** A set for the old filters, if it is still loading, is not needed any more; a saved set for the new ones is. */
    private fun loadFiltered() {
        loadJob?.cancel()
        load(forceRefresh = false)
    }

    private fun load(forceRefresh: Boolean) {
        val isAlreadyLoading = loadJob?.isActive == true
        if (!isAlreadyLoading) loadJob = coroutineScope.launch { requestPhotos(forceRefresh) }
    }

    private suspend fun requestPhotos(forceRefresh: Boolean) {
        updateIsLoading(true)

        repository.getRandomPhotos(
            query = uiState.value.toQuery(),
            forceRefresh = forceRefresh
        ).handleResponse(
            onSuccess = { photos -> showLoadedPhotos(photos) },
            onError = { error -> showLoadError(error) }
        )

        updateIsLoading(false)
    }

    private suspend fun showLoadError(error: ResponseError) {
        updateError(error)

        // The photos on screen stay: a failed shuffle goes to the snackbar, not in place of them.
        if (uiState.value.photos.isNotEmpty()) showErrorWithRetry(error) { load(forceRefresh = true) }
    }

    private fun updateIsLoading(isLoading: Boolean) {
        uiState.update { it.copy(isLoading = isLoading) }
    }

    /** The backend may repeat a photo in one set, and the grid fails on two cards with one key. */
    private fun showLoadedPhotos(photos: List<Photo>) {
        loadedPhotos.value = photos.distinctBy { photo -> photo.id }
        updateError(null)
    }

    private fun updatePhotos(photos: List<PhotoCardUi>) {
        uiState.update { it.copy(photos = photos) }
    }

    private fun updateError(error: ResponseError?) {
        uiState.update { it.copy(error = error) }
    }

    private fun UiState.toQuery() = RandomPhotoQuery(
        orientation = orientation,
        contentFilter = runIfOrNull(isStrictContent) { ContentFilter.High }
    )
}

sealed interface RandomNavigationEvent : BaseNavigationEvent {

    data class OpenPhoto(val photoId: String) : RandomNavigationEvent
}