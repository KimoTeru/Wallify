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
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.UiEvent
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.UiState
import org.kimoteru.wallify.feature.profile.presentation.ui.utils.ProfileFields
import org.kimoteru.wallify.feature.profile.presentation.ui.utils.ProfileGrid

@Serializable
sealed interface ProfileArgs {
    @Serializable
    data object CurrentUser : ProfileArgs

    @Serializable
    data class Username(val username: String) : ProfileArgs
}

object ProfileContract {
    enum class Tab { Photos, Collections }

    /** The order is the order of the fields in the form. */
    enum class EditField { Username, FirstName, LastName, Email, Portfolio, Location, Instagram, Bio }

    /** An empty text means "not set". */
    @Immutable
    data class EditForm(
        val values: Map<EditField, String>
    ) {

        /** The backend refuses a profile without a username. */
        val isValid: Boolean
            get() = this[EditField.Username].isNotBlank()

        operator fun get(field: EditField): String = values[field].orEmpty()

        fun with(field: EditField, value: String): EditForm = copy(values = values + (field to value))

        /** Only the fields that differ from [user] are sent; the others stay as they are on the backend. */
        fun changesTo(user: User): UpdateUserParams {
            val saved = of(user)
            fun changedOf(field: EditField): String? = this[field].trim().takeIf { it != saved[field] }

            return UpdateUserParams(
                username = changedOf(EditField.Username),
                firstName = changedOf(EditField.FirstName),
                lastName = changedOf(EditField.LastName),
                email = changedOf(EditField.Email),
                portfolioUrl = changedOf(EditField.Portfolio),
                location = changedOf(EditField.Location),
                bio = changedOf(EditField.Bio),
                instagramUsername = changedOf(EditField.Instagram)
            )
        }

        companion object {
            fun of(user: User): EditForm = EditForm(
                values = mapOf(
                    EditField.Username to user.username,
                    EditField.FirstName to user.firstName.orEmpty(),
                    EditField.LastName to user.lastName.orEmpty(),
                    EditField.Email to user.email.orEmpty(),
                    EditField.Portfolio to user.portfolioUrl.orEmpty(),
                    EditField.Location to user.location.orEmpty(),
                    EditField.Instagram to user.instagramUsername.orEmpty(),
                    EditField.Bio to user.bio.orEmpty()
                )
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
        val listImageQuality: ImageQuality = UserSettings.Default.listImageQuality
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

        /** The list keeps its old items; [onRetry] repeats the refresh. */
        data class RefreshFailed(val error: ResponseError, val onRetry: () -> Unit) : UiEvent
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

        ScreenOverlay {
            FormOverlay(
                isSheet = isSheet,
                title = stringResource(Res.string.profile_edit_title),
                isSaveEnabled = form.isValid && isEnabled,
                onSave = { obtainEvent(UiEvent.SaveEdit) },
                onDismiss = { obtainEvent(UiEvent.HideEdit) }
            ) {
                ProfileFields(
                    form = form,
                    enabled = isEnabled
                ) { field, value -> obtainEvent(UiEvent.UpdateEditField(field, value)) }
            }
        }
    }
}