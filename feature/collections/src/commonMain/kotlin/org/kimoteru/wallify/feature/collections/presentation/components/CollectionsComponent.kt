package org.kimoteru.wallify.feature.collections.presentation.components

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.kimoteru.wallify.core.common.extensions.nullIfBlank
import org.kimoteru.wallify.core.common.flow.mapDistinctBy
import org.kimoteru.wallify.core.domain.repository.CollectionRepository
import org.kimoteru.wallify.core.domain.usecase.invoke
import org.kimoteru.wallify.core.domain.usecase.settings.ObserveUserSettingsUseCase
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.presentation.base.BaseComponent
import org.kimoteru.wallify.core.presentation.base.BaseLogic
import org.kimoteru.wallify.core.presentation.base.BaseNavigationEvent
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.core.presentation.collection.toCardUi
import org.kimoteru.wallify.core.presentation.errors.CollectionApiError
import org.kimoteru.wallify.core.presentation.paging.cachedCards
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionForm
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionsContract.UiEvent
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionsContract.UiState
import org.koin.core.annotation.Factory

interface CollectionsComponent : BaseComponent<UiState, UiEvent> {
    val collections: Flow<PagingData<CollectionCardUi>>
}

/** Collections of the whole photo service, and the form of a new one, which opens once the backend has created it. */
@Factory
class CollectionsLogic(
    private val collectionRepository: CollectionRepository,
    private val observeUserSettings: ObserveUserSettingsUseCase
) : BaseLogic<UiState, UiEvent, CollectionsNavigationEvent>() {

    override val uiState: StateFlow<UiState>
        field = MutableStateFlow(UiState())

    val collections: Flow<PagingData<CollectionCardUi>> = collectionRepository.getCollectionsFlow().cachedCards(
        scope = coroutineScope,
        quality = uiState.mapDistinctBy { state -> state.listImageQuality }
    ) { collection, quality -> collection.toCardUi(quality) }

    override fun onCreate() {
        coroutineScope.launch {
            launch {
                observeUserSettings()
                    .mapDistinctBy { settings -> settings.listImageQuality }
                    .collect { quality -> updateListImageQuality(quality) }
            }
        }
    }

    override fun obtainUiEvent(event: UiEvent) {
        when (event) {
            is UiEvent.OpenCollection -> navigate(CollectionsNavigationEvent.OpenCollection(event.collectionId))
            is UiEvent.ShowForm -> updateForm(CollectionForm())
            is UiEvent.HideForm -> updateForm(null)
            is UiEvent.ChangeForm -> updateForm(uiState.value.form?.with(event.change))
            is UiEvent.SaveForm -> create()
            is UiEvent.ListRefreshError ->
                showListRefreshError(event.list, event.error, event.hasItems) { addListRetry(event.list) }
            is UiEvent.ListRefreshRetried -> removeListRetry(event.list)
        }
    }

    private fun create() {
        val state = uiState.value
        val form = state.form ?: return
        if (state.isSaving || !form.isValid) return

        coroutineScope.launch {
            updateIsSaving(true)

            // A failure keeps the form open with what was typed.
            handleResponse<PhotoCollection, CollectionApiError>(
                request = {
                    collectionRepository.createCollection(
                        title = form.title.trim(),
                        description = form.description.trim().nullIfBlank(),
                        isPrivate = form.isPrivate
                    )
                },
                onSuccess = { collection ->
                    updateForm(null)
                    navigate(CollectionsNavigationEvent.OpenCollection(collection.id))
                },
                onRetry = { create() }
            )

            updateIsSaving(false)
        }
    }

    private fun updateForm(form: CollectionForm?) {
        uiState.update { it.copy(form = form) }
    }

    private fun updateIsSaving(isSaving: Boolean) {
        uiState.update { it.copy(isSaving = isSaving) }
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
}

sealed interface CollectionsNavigationEvent : BaseNavigationEvent {
    data class OpenCollection(val collectionId: String) : CollectionsNavigationEvent
}