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

/** Collections of the whole photo service, and the form of a new one, which opens once the backend has created it. */
@Factory
class CollectionsLogic(
    private val repository: CollectionsScreenRepository
) : BaseLogic<UiState, UiEvent, CollectionsNavigationEvent>() {

    override val uiState: StateFlow<UiState>
        field = MutableStateFlow(UiState())

    /** The lists with a pressed "Try again", until they repeat themselves. */
    private val listRetries = ListRetries(::withListRetry) { retries -> updateListRetries(retries) }

    /** The cards of the collections of the photo service. */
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
            is UiEvent.SaveForm -> create()
            is UiEvent.ListRefreshError ->
                showListRefreshError(event.listKey, event.error, event.hasItems) { listRetries.add(event.listKey) }
            is UiEvent.ListRefreshRetried -> listRetries.remove(event.listKey)
        }
    }

    /** Creates the collection of an open and valid form, unless one is already on its way. */
    private fun create() {
        val form = uiState.value.form ?: return
        val canCreate = !uiState.value.isSaving && form.isValid

        if (canCreate) sendForm(form)
    }

    /** Sends [form] to the backend and opens the created collection. */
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
                onSuccess = { collection -> openCreated(collection.id) },
                onRetry = { create() }
            )

            updateIsSaving(false)
        }
    }

    /** Closes the form and shows the new collection [collectionId]. */
    private fun openCreated(collectionId: String) {
        updateForm(null)
        navigate(CollectionsNavigationEvent.OpenCollection(collectionId))
    }

    /** Opens, changes or closes (`null`) the form of a new collection. */
    private fun updateForm(form: CollectionForm?) {
        uiState.update { it.copy(form = form) }
    }

    /** Blocks the form while the creation is on its way. */
    private fun updateIsSaving(isSaving: Boolean) {
        uiState.update { it.copy(isSaving = isSaving) }
    }

    /** Follows the picture quality chosen in the settings. */
    private fun updateListImageQuality(quality: ImageQuality) {
        uiState.update { it.copy(listImageQuality = quality) }
    }

    /** Puts the lists that have to repeat themselves into the state. */
    private fun updateListRetries(retries: Set<Long>) {
        uiState.update { it.copy(listRetries = retries) }
    }
}