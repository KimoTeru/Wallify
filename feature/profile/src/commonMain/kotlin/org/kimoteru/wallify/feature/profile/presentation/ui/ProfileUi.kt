package org.kimoteru.wallify.feature.profile.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.paging.PagingData
import kotlinx.coroutines.flow.flowOf
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.common.extensions.Empty
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.adaptive.WindowType
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberWindowType
import org.kimoteru.wallify.core.designsystem.ui.blur.blurSource
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassIconButton
import org.kimoteru.wallify.core.designsystem.ui.glass.ScreenOverlay
import org.kimoteru.wallify.core.designsystem.ui.glass.rememberScreenPadding
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.UserPhotosOrder
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.model.stats.Statistics
import org.kimoteru.wallify.core.model.user.UpdateUserParams
import org.kimoteru.wallify.core.model.user.User
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.core.presentation.photo.AvatarUi
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.PhotoOrientationUi
import org.kimoteru.wallify.core.presentation.photo.UserPhotosOrderUi
import org.kimoteru.wallify.core.presentation.ui.FormOverlay
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_back
import org.kimoteru.wallify.core.resources.generated.resources.profile_edit_title
import org.kimoteru.wallify.feature.profile.presentation.components.ProfileComponent
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.EditField
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.UiEvent
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.UiState
import org.kimoteru.wallify.feature.profile.presentation.ui.utils.ProfileAboutFields
import org.kimoteru.wallify.feature.profile.presentation.ui.utils.ProfileGrid
import org.kimoteru.wallify.feature.profile.presentation.ui.utils.ProfileNameFields

@Serializable
sealed interface ProfileArgs {
    @Serializable
    data object CurrentUser : ProfileArgs

    @Serializable
    data class Username(val username: String) : ProfileArgs
}

object ProfileContract {
    enum class Tab { Photos, Collections }

    enum class EditField { Username, FirstName, LastName, Email, Portfolio, Location, Bio, Instagram }

    /** In every field an empty string means "not set". */
    @Immutable
    data class EditForm(
        val username: String,
        val firstName: String,
        val lastName: String,
        val email: String,
        val portfolio: String,
        val location: String,
        val bio: String,
        val instagram: String
    ) {

        /** The backend refuses a profile without a username. */
        val isValid: Boolean
            get() = username.isNotBlank()

        fun with(field: EditField, value: String): EditForm = when (field) {
            EditField.Username -> copy(username = value)
            EditField.FirstName -> copy(firstName = value)
            EditField.LastName -> copy(lastName = value)
            EditField.Email -> copy(email = value)
            EditField.Portfolio -> copy(portfolio = value)
            EditField.Location -> copy(location = value)
            EditField.Bio -> copy(bio = value)
            EditField.Instagram -> copy(instagram = value)
        }

        /** Only the fields that differ from [user] are sent; the others stay as they are on the backend. */
        fun changesTo(user: User): UpdateUserParams = UpdateUserParams(
            username = changedOf(username, user.username),
            firstName = changedOf(firstName, user.firstName),
            lastName = changedOf(lastName, user.lastName),
            email = changedOf(email, user.email),
            portfolioUrl = changedOf(portfolio, user.portfolioUrl),
            location = changedOf(location, user.location),
            bio = changedOf(bio, user.bio),
            instagramUsername = changedOf(instagram, user.instagramUsername)
        )

        /** `null` for an unchanged [text]: it is not sent. */
        private fun changedOf(text: String, saved: String?): String? = text.trim().takeIf { it != saved.orEmpty() }

        companion object {
            fun of(user: User): EditForm = EditForm(
                username = user.username,
                firstName = user.firstName.orEmpty(),
                lastName = user.lastName.orEmpty(),
                email = user.email.orEmpty(),
                portfolio = user.portfolioUrl.orEmpty(),
                location = user.location.orEmpty(),
                bio = user.bio.orEmpty(),
                instagram = user.instagramUsername.orEmpty()
            )
        }
    }

    @Immutable
    data class UiState(
        /** `null` until loaded. */
        val user: User? = null,
        val avatar: AvatarUi? = null,
        val userSubtitle: String = String.Empty,
        val statistics: Statistics? = null,
        val selectedTab: Tab = Tab.Photos,
        val orientations: List<PhotoOrientationUi> = PhotoOrientationUi.entries,
        /** `null` shows the photos of every orientation. */
        val orientation: PhotoOrientation? = null,
        val orders: List<UserPhotosOrderUi> = UserPhotosOrderUi.entries,
        /** The backend sorts by the date too when it is not told the order. */
        val order: UserPhotosOrder = UserPhotosOrder.Latest,
        val isLoading: Boolean = true,
        val error: ResponseError? = null,

        val isOwn: Boolean = false,

        /** `null` while the form is closed. */
        val editForm: EditForm? = null,
        val isSaving: Boolean = false,
        val listImageQuality: ImageQuality = UserSettings.Default.listImageQuality,
        /** Lists with a pressed "Try again" on a failed refresh, until they repeat ([UiEvent.ListRefreshError]). */
        val listRetries: Set<Long> = emptySet()
    ) : BaseContract.UiState

    sealed interface UiEvent : BaseContract.UiEvent {
        data object Retry : UiEvent

        data class SelectTab(val tab: Tab) : UiEvent

        data class ToggleOrientation(val orientation: PhotoOrientation) : UiEvent

        data class SelectOrder(val order: UserPhotosOrder) : UiEvent

        data class OpenCollection(val collectionId: String) : UiEvent

        data class OpenPhoto(val card: PhotoCardUi) : UiEvent

        data object Upload : UiEvent

        data object ShowEdit : UiEvent

        data object HideEdit : UiEvent

        data class UpdateEditField(val field: EditField, val value: String) : UiEvent

        data object SaveEdit : UiEvent

        /** A `null` [error] means the failure of the refresh is over. */
        data class ListRefreshError(val listKey: Long, val error: ResponseError?, val hasItems: Boolean) : UiEvent

        data class ListRefreshRetried(val listKey: Long) : UiEvent
    }
}

@Preview
@Composable
fun PreviewProfileUi() {
    AppTheme {
        ProfileUi(
            modifier = Modifier.background(AppTheme.color.basic.background),
            component = object : ProfileComponent {
                override val canNavigateBack = false
                override val photos = flowOf(PagingData.empty<PhotoCardUi>())
                override val collections = flowOf(PagingData.empty<CollectionCardUi>())

                @Composable
                override fun getUiState(): UiState = UiState()
            }
        )
    }
}

@Composable
fun ProfileUi(
    modifier: Modifier = Modifier,
    component: ProfileComponent
) {
    val uiState = component.getUiState()
    val obtainEvent = component::obtainUiEvent
    val screenPadding = rememberScreenPadding()
    val isSheet = rememberWindowType() == WindowType.Compact

    Box(modifier = modifier.fillMaxSize()) {
        // The grid is what the dock and the profile form blur; the back button is its sibling.
        ProfileGrid(
            modifier = Modifier
                .fillMaxSize()
                .blurSource(),
            uiState = uiState,
            photos = component.photos,
            collections = component.collections,
            contentPadding = screenPadding.full,
            obtainEvent = obtainEvent
        )

        if (component.canNavigateBack) {
            GlassIconButton(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(screenPadding.startHeader),
                icon = AppIcons.Back,
                contentDescription = stringResource(Res.string.common_back),
                onClick = { component.obtainBaseEvent(BaseContract.UiEvent.NavigateBack) }
            )
        }
    }

    uiState.editForm?.let { form ->
        val isEnabled = !uiState.isSaving
        val updateField = { field: EditField, value: String -> obtainEvent(UiEvent.UpdateEditField(field, value)) }

        ScreenOverlay {
            FormOverlay(
                isSheet = isSheet,
                title = stringResource(Res.string.profile_edit_title),
                isSaveEnabled = form.isValid && isEnabled,
                onSave = { obtainEvent(UiEvent.SaveEdit) },
                onDismiss = { obtainEvent(UiEvent.HideEdit) }
            ) {
                ProfileNameFields(form = form, enabled = isEnabled, onChange = updateField)
                ProfileAboutFields(form = form, enabled = isEnabled, onChange = updateField)
            }
        }
    }
}