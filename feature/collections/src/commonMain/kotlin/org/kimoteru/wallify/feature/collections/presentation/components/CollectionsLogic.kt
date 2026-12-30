package org.kimoteru.wallify.feature.collections.presentation.components

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.kimoteru.wallify.core.common.extensions.nullIfBlank
import org.kimoteru.wallify.core.common.flow.mapDistinctBy
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.presentation.base.BaseLogic
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.core.presentation.collection.toCardUi
import org.kimoteru.wallify.core.presentation.errors.CollectionApiError
import org.kimoteru.wallify.core.presentation.paging.ListRetries
import org.kimoteru.wallify.core.presentation.paging.cachedCards
import org.kimoteru.wallify.feature.collections.domain.CollectionsScreenRepository
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionForm
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionsContract.UiEvent
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionsContract.UiState
import org.koin.core.annotation.Factory

@Factory
class CollectionsLogic(
    private val repository: CollectionsScreenRepository
) : BaseLogic<UiState, UiEvent, CollectionsNavigationEvent>() {

    override val uiState: StateFlow<UiState>
        field = MutableStateFlow(UiState())

    private val listRetries = ListRetries(::withListRetry) { retries -> updateListRetries(retries) }

    val collections: Flow<PagingData<CollectionCardUi>> = repository.collections.cachedCards(
        scope = coroutineScope,
        quality = uiState.mapDistinctBy { state -> state.listImageQuality }
    ) { collection, quality -> collection.toCardUi(quality) }

    override fun onCreate() {
        coroutineScope.launch {
            launch {
                repository.listImageQuality.collect { quality -> updateListImageQuality(quality) }
            }
        }
    }

    override fun obtainUiEvent(event: UiEvent) {
        when (event) {
            is UiEvent.OpenCollection -> navigate(CollectionsNavigationEvent.OpenCollection(event.collectionId))
            is UiEvent.ShowForm -> updateForm(CollectionForm())
            is UiEvent.HideForm -> updateForm(null)
            is UiEvent.UpdateForm -> updateForm(uiState.value.form?.with(event.change))
            is UiEvent.SaveForm -> createCollection()
            is UiEvent.ListRefreshError ->
                showListRefreshError(event.listKey, event.error, event.hasItems) { listRetries.add(event.listKey) }
            is UiEvent.ListRefreshRetried -> listRetries.remove(event.listKey)
        }
    }

    private fun createCollection() {
        val form = uiState.value.form ?: return
        val canCreate = !uiState.value.isSaving && form.isValid

        if (canCreate) sendForm(form)
    }

    private fun sendForm(form: CollectionForm) {
        coroutineScope.launch {
            updateIsSaving(true)

            // A failure keeps the form open with what was typed.
            handleResponse<PhotoCollection, CollectionApiError>(
                request = {
                    repository.createCollection(
                        title = form.title.trim(),
                        description = form.description.trim().nullIfBlank(),
                        isPrivate = form.isPrivate
                    )
                },
                onSuccess = { collection -> navigateCreatedCollection(collection.id) },
                onRetry = { createCollection() }
            )

            updateIsSaving(false)
        }
    }

    private fun navigateCreatedCollection(collectionId: String) {
        updateForm(null)
        navigate(CollectionsNavigationEvent.OpenCollection(collectionId))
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

    private fun updateListRetries(retries: Set<Long>) {
        uiState.update { it.copy(listRetries = retries) }
    }
}