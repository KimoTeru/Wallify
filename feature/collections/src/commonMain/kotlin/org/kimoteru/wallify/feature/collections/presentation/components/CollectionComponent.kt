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
import org.kimoteru.wallify.core.domain.repository.CollectionRepository
import org.kimoteru.wallify.core.domain.repository.UserRepository
import org.kimoteru.wallify.core.domain.usecase.invoke
import org.kimoteru.wallify.core.domain.usecase.settings.ObserveUserSettingsUseCase
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.presentation.base.BaseComponent
import org.kimoteru.wallify.core.presentation.base.BaseLogic
import org.kimoteru.wallify.core.presentation.base.BaseNavigationEvent
import org.kimoteru.wallify.core.presentation.collection.toCardUi
import org.kimoteru.wallify.core.presentation.errors.CollectionApiError
import org.kimoteru.wallify.core.presentation.paging.cachedCards
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.forQuality
import org.kimoteru.wallify.core.presentation.photo.toAvatarUi
import org.kimoteru.wallify.core.presentation.photo.toCardUi
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.Tab
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.UiEvent
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.UiState
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionForm
import org.koin.core.annotation.Factory
import org.koin.core.annotation.InjectedParam

interface CollectionComponent : BaseComponent<UiState, UiEvent> {
    val photos: Flow<PagingData<PhotoCardUi>>
}

/**
 * One collection: its photos, similar collections and, for a collection of the signed-in user, its change and
 * removal. The similar ones cost a request, so they are loaded only when their tab is opened.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Factory
class CollectionLogic(
    @InjectedParam private val collectionId: String,
    private val collectionRepository: CollectionRepository,
    private val userRepository: UserRepository,
    private val observeUserSettings: ObserveUserSettingsUseCase
) : BaseLogic<UiState, UiEvent, CollectionNavigationEvent>() {

    override val uiState: StateFlow<UiState>
        field = MutableStateFlow(UiState())

    /** Every change follows the collection in the database again, and the backend is asked again (a retry). */
    private val reloadKey = MutableStateFlow(0)

    /** The same for the similar collections. */
    private val relatedReloadKey = MutableStateFlow(0)

    private val listImageQuality: Flow<ImageQuality> = uiState.mapDistinctBy { state -> state.listImageQuality }

    val photos: Flow<PagingData<PhotoCardUi>> = uiState
        .mapDistinctBy { state -> state.orientation }
        .flatMapLatest { orientation ->
            collectionRepository.getCollectionPhotosFlow(id = collectionId, orientation = orientation)
        }
        .cachedCards(coroutineScope, listImageQuality) { photo, quality ->
            photo.toCardUi(
                imageUrl = photo.urls.forQuality(quality),
                lowImageUrl = photo.urls.forQuality(ImageQuality.Low)
            )
        }

    override fun onCreate() {
        coroutineScope.launch {
            launch {
                observeUserSettings()
                    .mapDistinctBy { settings -> settings.listImageQuality }
                    .collect { quality -> updateListImageQuality(quality) }
            }

            launch {
                reloadKey
                    .flatMapLatest { collectionRepository.getCollectionFlow(collectionId) }
                    .collect { resource ->
                        when (resource) {
                            is Resource.Loading -> showLoading()
                            is Resource.Success -> showCollection(resource.data)
                            is Resource.Error -> showLoadError(resource.error)
                        }
                    }
            }

            launch {
                userRepository.currentUser
                    .mapDistinctBy { user -> user?.id }
                    .collect { userId -> updateCurrentUserId(userId) }
            }

            launch {
                combine(
                    uiState.mapDistinctBy { state -> state.selectedTab == Tab.Related },
                    relatedReloadKey
                ) { isShown, _ -> isShown }
                    .flatMapLatest { isShown ->
                        if (isShown) collectionRepository.getRelatedCollectionsFlow(collectionId) else emptyFlow()
                    }
                    .combine(listImageQuality) { resource, quality -> resource to quality }
                    .collect { (resource, quality) ->
                        when (resource) {
                            is Resource.Loading -> showRelatedLoading()
                            is Resource.Success -> showRelated(resource.data, quality)
                            is Resource.Error -> showRelatedError(resource.error)
                        }
                    }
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
            is UiEvent.OpenAuthor -> uiState.value.collection?.user?.username?.let { username ->
                navigate(CollectionNavigationEvent.OpenProfile(username))
            }

            is UiEvent.ShowEdit -> updateForm(uiState.value.collection?.let(CollectionForm::of))
            is UiEvent.HideEdit -> updateForm(null)
            is UiEvent.ChangeForm -> updateForm(uiState.value.form?.with(event.change))
            is UiEvent.SaveEdit -> saveEdit()
            is UiEvent.ShowDelete -> updateIsDeleteVisible(true)
            is UiEvent.HideDelete -> updateIsDeleteVisible(false)
            is UiEvent.Delete -> delete()
            is UiEvent.ListRefreshError ->
                showListRefreshError(event.list, event.error, event.hasItems) { addListRetry(event.list) }
            is UiEvent.ListRefreshRetried -> removeListRetry(event.list)
        }
    }

    /** The chosen orientation chip, tapped again, shows the photos of every orientation. */
    private fun toggleOrientation(orientation: PhotoOrientation) {
        uiState.update { it.copy(orientation = orientation.takeIf { chosen -> chosen != it.orientation }) }
    }

    private fun saveEdit() {
        val state = uiState.value
        val form = state.form ?: return
        if (state.isSaving || !form.isValid) return

        coroutineScope.launch {
            updateIsSaving(true)

            // The repository writes the answer into the database, and the flow of the collection brings it here.
            handleResponse<PhotoCollection, CollectionApiError>(
                request = {
                    collectionRepository.updateCollection(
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
        updateIsDeleteVisible(false)
        val isIdle = !uiState.value.isDeleting

        if (isIdle) sendDelete()
    }

    /** Removes the collection and closes exactly its screen: another one may lie over it by the time of the answer. */
    private fun sendDelete() {
        coroutineScope.launch {
            updateIsDeleting(true)

            handleResponse<Unit, CollectionApiError>(
                request = { collectionRepository.deleteCollection(collectionId) },
                onSuccess = { navigate(CollectionNavigationEvent.Close) },
                onRetry = { delete() }
            )

            updateIsDeleting(false)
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

    private fun updateIsDeleteVisible(isVisible: Boolean) {
        uiState.update { it.copy(isDeleteVisible = isVisible) }
    }

    private fun updateIsDeleting(isDeleting: Boolean) {
        uiState.update { it.copy(isDeleting = isDeleting) }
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

sealed interface CollectionNavigationEvent : BaseNavigationEvent {
    /** The collection is gone: its screen leaves, wherever it lies in the stack. */
    data object Close : CollectionNavigationEvent

    data class OpenPhoto(val photoId: String) : CollectionNavigationEvent
    data class OpenCollection(val collectionId: String) : CollectionNavigationEvent
    data class OpenProfile(val username: String) : CollectionNavigationEvent
}