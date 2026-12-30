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
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionArgs
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.Tab
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.UiEvent
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.UiState
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionForm
import org.koin.core.annotation.Factory
import org.koin.core.annotation.InjectedParam

/** The similar collections cost a request, so they are loaded only when their tab is opened. */
@OptIn(ExperimentalCoroutinesApi::class)
@Factory
class CollectionLogic(
    @InjectedParam private val args: CollectionArgs,
    private val repository: CollectionScreenRepository
) : BaseLogic<UiState, UiEvent, CollectionNavigationEvent>() {

    override val uiState: StateFlow<UiState>
        field = MutableStateFlow(UiState())

    private val listRetries = ListRetries(::withListRetry) { retries -> updateListRetries(retries) }

    /** Every change follows the collection in the database again, and the backend is asked again (a retry). */
    private val reloadKey = MutableStateFlow(0)

    private val relatedReloadKey = MutableStateFlow(0)

    private val listImageQuality: Flow<ImageQuality> = uiState.mapDistinctBy { state -> state.listImageQuality }

    val photos: Flow<PagingData<PhotoCardUi>> = uiState
        .mapDistinctBy { state -> state.orientation }
        .flatMapLatest { orientation -> repository.getPhotosFlow(id = args.collectionId, orientation = orientation) }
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
                    .flatMapLatest { repository.getCollectionFlow(args.collectionId) }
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
                        if (isShown) repository.getRelatedCollectionsFlow(args.collectionId) else emptyFlow()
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
            is UiEvent.Delete -> deleteCollection()
            is UiEvent.ListRefreshError ->
                showListRefreshError(event.listKey, event.error, event.hasItems) { listRetries.add(event.listKey) }
            is UiEvent.ListRefreshRetried -> listRetries.remove(event.listKey)
        }
    }

    private fun openAuthor() {
        val username = uiState.value.collection?.user?.username
        if (username != null) navigate(CollectionNavigationEvent.OpenProfile(username))
    }

    private fun showEdit() {
        updateForm(uiState.value.collection?.let(CollectionForm::of))
    }

    private fun toggleOrientation(orientation: PhotoOrientation) {
        uiState.update { it.copy(orientation = orientation.toggled(it.orientation)) }
    }

    private fun saveEdit() {
        val form = uiState.value.form ?: return
        val canSave = !uiState.value.isSaving && form.isValid

        if (canSave) sendEdit(form)
    }

    private fun sendEdit(form: CollectionForm) {
        coroutineScope.launch {
            updateIsSaving(true)

            // The repository writes the answer into the database, and the flow of the collection brings it here.
            handleResponse<PhotoCollection, CollectionApiError>(
                request = {
                    repository.updateCollection(
                        id = args.collectionId,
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

    private fun deleteCollection() {
        updateIsVisibleDelete(false)
        val isIdle = !uiState.value.isDeleting

        if (isIdle) sendDelete()
    }

    /** Closes exactly its screen: another one may lie over it by the time of the answer. */
    private fun sendDelete() {
        coroutineScope.launch {
            updateIsDeleting(true)

            handleResponse<Unit, CollectionApiError>(
                request = { repository.deleteCollection(args.collectionId) },
                onSuccess = { navigate(CollectionNavigationEvent.Close) },
                onRetry = { deleteCollection() }
            )

            updateIsDeleting(false)
        }
    }

    private fun showResource(resource: Resource<PhotoCollection>) {
        when (resource) {
            is Resource.Loading -> showLoading()
            is Resource.Success -> showCollection(resource.data)
            is Resource.Error -> showLoadError(resource.error)
        }
    }

    private fun showRelatedResource(resource: Resource<List<PhotoCollection>>, quality: ImageQuality) {
        when (resource) {
            is Resource.Loading -> showRelatedLoading()
            is Resource.Success -> showRelated(resource.data, quality)
            is Resource.Error -> showRelatedError(resource.error)
        }
    }

    private fun showLoading() {
        uiState.update { it.copy(isLoading = true, error = null) }
    }

    private fun showLoadError(error: ResponseError) {
        uiState.update { it.copy(isLoading = false, error = error) }
    }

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

    private fun showRelatedLoading() {
        uiState.update { it.copy(isRelatedLoading = true, relatedError = null) }
    }

    private fun showRelated(related: List<PhotoCollection>, quality: ImageQuality) {
        val cards = related.map { collection -> collection.toCardUi(quality) }
        uiState.update { it.copy(related = cards, isRelatedLoading = false, relatedError = null) }
    }

    private fun showRelatedError(error: ResponseError) {
        uiState.update { it.copy(isRelatedLoading = false, relatedError = error) }
    }

    private fun updateCurrentUserId(userId: String?) {
        uiState.update { it.copy(currentUserId = userId) }
    }

    private fun updateSelectedTab(tab: Tab) {
        uiState.update { it.copy(selectedTab = tab) }
    }

    private fun updateForm(form: CollectionForm?) {
        uiState.update { it.copy(form = form) }
    }

    private fun updateIsSaving(isSaving: Boolean) {
        uiState.update { it.copy(isSaving = isSaving) }
    }

    private fun updateIsVisibleDelete(isVisible: Boolean) {
        uiState.update { it.copy(isVisibleDelete = isVisible) }
    }

    private fun updateIsDeleting(isDeleting: Boolean) {
        uiState.update { it.copy(isDeleting = isDeleting) }
    }

    private fun updateListImageQuality(quality: ImageQuality) {
        uiState.update { it.copy(listImageQuality = quality) }
    }

    private fun updateListRetries(retries: Set<Long>) {
        uiState.update { it.copy(listRetries = retries) }
    }
}