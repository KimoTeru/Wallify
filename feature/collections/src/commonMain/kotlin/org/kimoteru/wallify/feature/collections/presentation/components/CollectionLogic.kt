package org.kimoteru.wallify.feature.collections.presentation.components

import androidx.paging.PagingData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.kimoteru.wallify.core.common.flow.mapDistinctBy
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.presentation.base.BaseLogic
import org.kimoteru.wallify.core.presentation.collection.toCardUi
import org.kimoteru.wallify.core.presentation.errors.CollectionApiError
import org.kimoteru.wallify.core.presentation.paging.ListRetries
import org.kimoteru.wallify.core.presentation.paging.cachedCards
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.forQuality
import org.kimoteru.wallify.core.presentation.photo.toAvatarUi
import org.kimoteru.wallify.core.presentation.photo.toCardUi
import org.kimoteru.wallify.core.presentation.photo.toggled
import org.kimoteru.wallify.feature.collections.domain.CollectionScreenRepository
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.Tab
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.UiEvent
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.UiState
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionForm
import org.koin.core.annotation.Factory
import org.koin.core.annotation.InjectedParam

/**
 * One collection: its photos, similar collections and, for a collection of the signed-in user, its change and
 * removal. The similar ones cost a request, so they are loaded only when their tab is opened.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Factory
class CollectionLogic(
    @InjectedParam private val collectionId: String,
    private val repository: CollectionScreenRepository
) : BaseLogic<UiState, UiEvent, CollectionNavigationEvent>() {

    override val uiState: StateFlow<UiState>
        field = MutableStateFlow(UiState())

    /** The lists with a pressed "Try again", until they repeat themselves. */
    private val listRetries = ListRetries(::withListRetry) { retries -> updateListRetries(retries) }

    /** Every change follows the collection in the database again, and the backend is asked again (a retry). */
    private val reloadKey = MutableStateFlow(0)

    /** The same for the similar collections. */
    private val relatedReloadKey = MutableStateFlow(0)

    /** The quality the cards of the screen are built with. */
    private val listImageQuality: Flow<ImageQuality> = uiState.mapDistinctBy { state -> state.listImageQuality }

    /** The cards of the photos of the collection in the chosen orientation. */
    val photos: Flow<PagingData<PhotoCardUi>> = uiState
        .mapDistinctBy { state -> state.orientation }
        .flatMapLatest { orientation -> repository.getPhotosFlow(id = collectionId, orientation = orientation) }
        .cachedCards(coroutineScope, listImageQuality) { photo, quality ->
            photo.toCardUi(
                imageUrl = photo.urls.forQuality(quality),
                lowImageUrl = photo.urls.forQuality(ImageQuality.Low)
            )
        }

    override fun onCreate() {
        coroutineScope.launch {
            launch {
                repository.listImageQuality.collect { quality -> updateListImageQuality(quality) }
            }

            launch {
                reloadKey
                    .flatMapLatest { repository.getCollectionFlow(collectionId) }
                    .collect { resource -> showResource(resource) }
            }

            launch {
                repository.currentUserId.collect { userId -> updateCurrentUserId(userId) }
            }

            launch {
                combine(
                    uiState.mapDistinctBy { state -> state.selectedTab == Tab.Related },
                    relatedReloadKey
                ) { isShown, _ -> isShown }
                    .flatMapLatest { isShown ->
                        if (isShown) repository.getRelatedCollectionsFlow(collectionId) else emptyFlow()
                    }
                    .combine(listImageQuality) { resource, quality -> resource to quality }
                    .collect { (resource, quality) -> showRelatedResource(resource, quality) }
            }
        }
    }

    override fun obtainUiEvent(event: UiEvent) {
        when (event) {
            is UiEvent.Retry -> reloadKey.update { it.inc() }
            is UiEvent.RetryRelated -> relatedReloadKey.update { it.inc() }
            is UiEvent.SelectTab -> updateSelectedTab(event.tab)
            is UiEvent.ToggleOrientation -> toggleOrientation(event.orientation)
            is UiEvent.OpenPhoto -> navigate(CollectionNavigationEvent.OpenPhoto(event.photoId))
            is UiEvent.OpenCollection -> navigate(CollectionNavigationEvent.OpenCollection(event.collectionId))
            is UiEvent.OpenAuthor -> openAuthor()
            is UiEvent.ShowEdit -> showEdit()
            is UiEvent.HideEdit -> updateForm(null)
            is UiEvent.UpdateForm -> updateForm(uiState.value.form?.with(event.change))
            is UiEvent.SaveEdit -> saveEdit()
            is UiEvent.ShowDelete -> updateIsVisibleDelete(true)
            is UiEvent.HideDelete -> updateIsVisibleDelete(false)
            is UiEvent.Delete -> delete()
            is UiEvent.ListRefreshError ->
                showListRefreshError(event.listKey, event.error, event.hasItems) { listRetries.add(event.listKey) }
            is UiEvent.ListRefreshRetried -> listRetries.remove(event.listKey)
        }
    }

    /** Opens the profile of the author, when the collection has one. */
    private fun openAuthor() {
        val username = uiState.value.collection?.user?.username
        if (username != null) navigate(CollectionNavigationEvent.OpenProfile(username))
    }

    /** Opens the form filled with what the collection has now. */
    private fun showEdit() {
        updateForm(uiState.value.collection?.let(CollectionForm::of))
    }

    /** The chosen orientation chip, tapped again, shows the photos of every orientation. */
    private fun toggleOrientation(orientation: PhotoOrientation) {
        uiState.update { it.copy(orientation = orientation.toggled(it.orientation)) }
    }

    /** Sends the change of an open and valid form, unless one is already on its way. */
    private fun saveEdit() {
        val form = uiState.value.form ?: return
        val canSave = !uiState.value.isSaving && form.isValid

        if (canSave) sendEdit(form)
    }

    /** Sends [form] to the backend and closes it on success. */
    private fun sendEdit(form: CollectionForm) {
        coroutineScope.launch {
            updateIsSaving(true)

            // The repository writes the answer into the database, and the flow of the collection brings it here.
            handleResponse<PhotoCollection, CollectionApiError>(
                request = {
                    repository.updateCollection(
                        id = collectionId,
                        title = form.title.trim(),
                        description = form.description.trim(),
                        isPrivate = form.isPrivate
                    )
                },
                onSuccess = { updateForm(null) },
                onRetry = { saveEdit() }
            )

            updateIsSaving(false)
        }
    }

    /** Asks to remove the collection, unless it is already being removed. */
    private fun delete() {
        updateIsVisibleDelete(false)
        val isIdle = !uiState.value.isDeleting

        if (isIdle) sendDelete()
    }

    /** Removes the collection and closes exactly its screen: another one may lie over it by the time of the answer. */
    private fun sendDelete() {
        coroutineScope.launch {
            updateIsDeleting(true)

            handleResponse<Unit, CollectionApiError>(
                request = { repository.deleteCollection(collectionId) },
                onSuccess = { navigate(CollectionNavigationEvent.Close) },
                onRetry = { delete() }
            )

            updateIsDeleting(false)
        }
    }

    /** Puts the answer about the collection into the state. */
    private fun showResource(resource: Resource<PhotoCollection>) {
        when (resource) {
            is Resource.Loading -> showLoading()
            is Resource.Success -> showCollection(resource.data)
            is Resource.Error -> showLoadError(resource.error)
        }
    }

    /** Puts the answer about the similar collections into the state. */
    private fun showRelatedResource(resource: Resource<List<PhotoCollection>>, quality: ImageQuality) {
        when (resource) {
            is Resource.Loading -> showRelatedLoading()
            is Resource.Success -> showRelated(resource.data, quality)
            is Resource.Error -> showRelatedError(resource.error)
        }
    }

    /** Nothing is saved yet: the header waits for the backend, a failure of the last try is over. */
    private fun showLoading() {
        uiState.update { it.copy(isLoading = true, error = null) }
    }

    /** Nothing is saved and the backend failed: the failure takes the screen. */
    private fun showLoadError(error: ResponseError) {
        uiState.update { it.copy(isLoading = false, error = error) }
    }

    /** Fills the header with the collection and the avatar of its author. */
    private fun showCollection(collection: PhotoCollection) {
        uiState.update {
            it.copy(
                collection = collection,
                author = collection.user?.let { user -> user.toAvatarUi(imageUrl = user.profileImage?.small) },
                isLoading = false,
                error = null
            )
        }
    }

    /** The tab of the similar collections waits for the backend. */
    private fun showRelatedLoading() {
        uiState.update { it.copy(isRelatedLoading = true, relatedError = null) }
    }

    /** Puts the cards of the similar collections on their tab. */
    private fun showRelated(related: List<PhotoCollection>, quality: ImageQuality) {
        val cards = related.map { collection -> collection.toCardUi(quality) }
        uiState.update { it.copy(related = cards, isRelatedLoading = false, relatedError = null) }
    }

    /** The similar collections could not be loaded: their tab shows the failure. */
    private fun showRelatedError(error: ResponseError) {
        uiState.update { it.copy(isRelatedLoading = false, relatedError = error) }
    }

    /** Remembers who is signed in, which decides whether the collection is their own. */
    private fun updateCurrentUserId(userId: String?) {
        uiState.update { it.copy(currentUserId = userId) }
    }

    /** Shows the photos or the similar collections. */
    private fun updateSelectedTab(tab: Tab) {
        uiState.update { it.copy(selectedTab = tab) }
    }

    /** Opens, changes or closes (`null`) the form of the collection. */
    private fun updateForm(form: CollectionForm?) {
        uiState.update { it.copy(form = form) }
    }

    /** Blocks the form while the change is on its way. */
    private fun updateIsSaving(isSaving: Boolean) {
        uiState.update { it.copy(isSaving = isSaving) }
    }

    /** Opens or closes the question about the removal. */
    private fun updateIsVisibleDelete(isVisible: Boolean) {
        uiState.update { it.copy(isVisibleDelete = isVisible) }
    }

    /** Keeps a second removal from being sent while the first is on its way. */
    private fun updateIsDeleting(isDeleting: Boolean) {
        uiState.update { it.copy(isDeleting = isDeleting) }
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