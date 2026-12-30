package org.kimoteru.wallify.feature.profile.presentation.components

import androidx.paging.PagingData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.kimoteru.wallify.core.common.flow.mapDistinctBy
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.successData
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.UserPhotosOrder
import org.kimoteru.wallify.core.model.stats.Statistics
import org.kimoteru.wallify.core.model.user.UpdateUserParams
import org.kimoteru.wallify.core.model.user.User
import org.kimoteru.wallify.core.presentation.base.BaseLogic
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.core.presentation.collection.toCardUi
import org.kimoteru.wallify.core.presentation.errors.ProfileApiError
import org.kimoteru.wallify.core.presentation.paging.ListRetries
import org.kimoteru.wallify.core.presentation.paging.cachedCards
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.forQuality
import org.kimoteru.wallify.core.presentation.photo.toCardUi
import org.kimoteru.wallify.core.presentation.photo.toggled
import org.kimoteru.wallify.feature.profile.domain.ProfileScreenRepository
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.EditField
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.EditForm
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.Tab
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.UiEvent
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.UiState
import org.koin.core.annotation.Factory
import org.koin.core.annotation.InjectedParam

/**
 * The own profile waits for the session to publish the signed-in user. The API cannot upload photos: the user is sent
 * to the page of the photo service, and the photos are loaded again when they are back.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Factory
class ProfileLogic(
    @InjectedParam private val target: ProfileTarget,
    private val repository: ProfileScreenRepository
) : BaseLogic<UiState, UiEvent, ProfileNavigationEvent>() {

    override val uiState: StateFlow<UiState>
        field = MutableStateFlow(UiState())

    private val listRetries = ListRetries(::withListRetry) { retries -> updateListRetries(retries) }

    /** The login the profile is asked for: the own one follows a change of it. */
    private val username: Flow<String> = when (target) {
        is ProfileTarget.CurrentUser -> repository.currentUser.filterNotNull().mapDistinctBy { it.username }
        is ProfileTarget.Username -> followedUsername(target.username)
    }

    /** Every change builds the photo list again, which loads it from the backend if it was made stale. */
    private val photosReloadKey = MutableStateFlow(0)

    /** Every change follows the user and the statistics in the database again, and the backend is asked again. */
    private val profileReloadKey = MutableStateFlow(0)

    private val profileUsername: Flow<String> = combine(username, profileReloadKey) { login, _ -> login }

    private val listImageQuality: Flow<ImageQuality> = uiState.mapDistinctBy { state -> state.listImageQuality }

    val photos: Flow<PagingData<PhotoCardUi>> = combine(
        username,
        uiState.mapDistinctBy { state -> state.orientation to state.order },
        photosReloadKey
    ) { login, filters, _ -> login to filters }
        .flatMapLatest { (login, filters) ->
            val (orientation, order) = filters
            repository.getPhotosFlow(username = login, order = order, orientation = orientation)
        }
        .cachedCards(coroutineScope, listImageQuality) { photo, quality -> photo.toCard(quality) }

    val collections: Flow<PagingData<CollectionCardUi>> = username
        .flatMapLatest { login -> repository.getCollectionsFlow(login) }
        .cachedCards(coroutineScope, listImageQuality) { collection, quality -> collection.toCardUi(quality) }

    private var isUploadPending = false

    override fun onCreate() {
        coroutineScope.launch {
            launch {
                repository.listImageQuality.collect { quality -> updateListImageQuality(quality) }
            }

            launch {
                profileUsername
                    .flatMapLatest { login -> repository.getUserFlow(login) }
                    .collect { resource -> showResource(resource) }
            }

            // One number for one more request: worth it for the author of the photos, not for every opened profile.
            if (target is ProfileTarget.CurrentUser) launch {
                profileUsername
                    .flatMapLatest { login -> repository.getStatisticsFlow(login) }
                    .successData()
                    .collect { statistics -> updateStatistics(statistics) }
            }
        }

        showSavedUser()
    }

    override fun onResume() {
        if (isUploadPending) reloadAfterUpload()
    }

    override fun obtainUiEvent(event: UiEvent) {
        when (event) {
            is UiEvent.Retry -> reloadProfile()
            is UiEvent.SelectTab -> updateSelectedTab(event.tab)
            is UiEvent.ToggleOrientation -> toggleOrientation(event.orientation)
            is UiEvent.SelectOrder -> updateOrder(event.order)
            is UiEvent.OpenCollection -> navigate(ProfileNavigationEvent.OpenCollection(event.collectionId))
            is UiEvent.OpenPhoto -> navigate(ProfileNavigationEvent.OpenPhoto(event.photoId))
            is UiEvent.Upload -> openUploadPage()
            is UiEvent.ShowEdit -> showEdit()
            is UiEvent.HideEdit -> updateEditForm(null)
            is UiEvent.UpdateEditField -> updateEditField(event.field, event.value)
            is UiEvent.SaveEdit -> saveEdit()
            is UiEvent.ListRefreshError ->
                showListRefreshError(event.listKey, event.error, event.hasItems) { listRetries.add(event.listKey) }
            is UiEvent.ListRefreshRetried -> listRetries.remove(event.listKey)
        }
    }

    /**
     * [openedAs], until the shown user turns out to be the signed-in one: then their current login, so the own profile
     * opened from a photo survives a new one.
     */
    private fun followedUsername(openedAs: String): Flow<String> = combine(
        repository.currentUser,
        uiState.mapDistinctBy { state -> state.user?.id }
    ) { current, shownId ->
        current?.username?.takeIf { current.id == shownId } ?: openedAs
    }.distinctUntilChanged()

    /** The own profile opens with the saved signed-in user, so it is never empty while the backend answers. */
    private fun showSavedUser() {
        val saved = repository.currentUser.value.takeIf { target is ProfileTarget.CurrentUser } ?: return
        showUser(saved)
    }

    /** `flatMapLatest` drops the failed subscriptions and follows the user and the statistics again. */
    private fun reloadProfile() {
        profileReloadKey.update { it.inc() }
    }

    private fun openUploadPage() {
        isUploadPending = true
        intentNavigator.openUrl(repository.uploadPageUrl)
    }

    private fun reloadAfterUpload() {
        isUploadPending = false
        coroutineScope.launch {
            repository.invalidatePhotos(username.first())
            photosReloadKey.update { it.inc() }
            reloadProfile()
        }
    }

    private fun showEdit() {
        val user = uiState.value.user ?: return
        updateEditForm(EditForm.of(user))
    }

    private fun updateEditField(field: EditField, value: String) {
        val form = uiState.value.editForm ?: return
        updateEditForm(form.with(field, value))
    }

    private fun saveEdit() {
        val state = uiState.value
        val form = state.editForm ?: return
        val user = state.user ?: return
        val isBlocked = state.isSaving || !form.isValid

        when {
            isBlocked -> Unit
            // Nothing to save: the request would cost one of the few of the hour.
            form.changesTo(user) == UpdateUserParams() -> updateEditForm(null)
            else -> sendEdit(form, user)
        }
    }

    private fun sendEdit(form: EditForm, user: User) {
        coroutineScope.launch {
            updateIsSaving(true)

            // A failure keeps the form open with what was typed; the snackbar over it names the failure, and its
            // repeat saves the form as it is then.
            handleResponse<User, ProfileApiError>(
                request = { repository.updateProfile(form.changesTo(user)) },
                onSuccess = { updateEditForm(null) },
                onRetry = { saveEdit() }
            )

            updateIsSaving(false)
        }
    }

    private fun showResource(resource: Resource<User>) {
        when (resource) {
            is Resource.Loading -> uiState.showLoading()
            is Resource.Success -> showUser(resource.data)
            is Resource.Error -> uiState.showLoadError(resource.error)
        }
    }

    private fun showUser(user: User) {
        val isOwn = target is ProfileTarget.CurrentUser || user.id == repository.currentUser.value?.id
        uiState.showUser(user, isOwn)
    }

    private fun updateStatistics(statistics: Statistics) {
        uiState.update { it.copy(statistics = statistics) }
    }

    private fun updateSelectedTab(tab: Tab) {
        uiState.update { it.copy(selectedTab = tab) }
    }

    private fun toggleOrientation(orientation: PhotoOrientation) {
        uiState.update { it.copy(orientation = orientation.toggled(it.orientation)) }
    }

    private fun updateOrder(order: UserPhotosOrder) {
        uiState.update { it.copy(order = order) }
    }

    private fun updateEditForm(form: EditForm?) {
        uiState.update { it.copy(editForm = form) }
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

    /** All photos of a profile are the same author's, so the cards show none. */
    private fun Photo.toCard(quality: ImageQuality): PhotoCardUi = toCardUi(
        imageUrl = urls.forQuality(quality),
        lowImageUrl = urls.forQuality(ImageQuality.Low),
        withAuthor = false
    )
}