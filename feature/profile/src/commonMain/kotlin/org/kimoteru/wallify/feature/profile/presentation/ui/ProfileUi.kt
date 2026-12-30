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
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.common.extensions.Empty
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.adaptive.WindowType
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberWindowType
import org.kimoteru.wallify.core.designsystem.ui.blur.blurSource
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassIconButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLevel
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
import org.kimoteru.wallify.core.presentation.base.BaseContract.UiEvent
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.UiState
import org.kimoteru.wallify.core.presentation.photo.AvatarUi
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.PhotoOrientationUi
import org.kimoteru.wallify.core.presentation.photo.UserPhotosOrderUi
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_back
import org.kimoteru.wallify.feature.profile.presentation.components.ProfileComponent
import org.kimoteru.wallify.feature.profile.presentation.ui.utils.ProfileEditOverlay
import org.kimoteru.wallify.feature.profile.presentation.ui.utils.ProfileGrid

/** State and events of the profile screen. */
object ProfileContract {
    /** The lists under the header of the profile. */
    enum class Tab { Photos, Collections }

    /** Fields of the profile form. */
    enum class EditField { Username, FirstName, LastName, Email, Portfolio, Location, Bio, Instagram }

    /** Text of the profile form: every field is a string, an empty one means "not set". */
    @Immutable
    data class EditForm(
        /** The login. */
        val username: String,
        /** The first name. */
        val firstName: String,
        /** The last name. */
        val lastName: String,
        /** The address of the mail. */
        val email: String,
        /** The link to the portfolio. */
        val portfolio: String,
        /** Where the user lives. */
        val location: String,
        /** The text about the user. */
        val bio: String,
        /** The login on Instagram. */
        val instagram: String
    ) {

        /** The backend refuses a profile without a username. */
        val isValid: Boolean
            get() = username.isNotBlank()

        /** The form with [value] typed into [field]. */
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

        /** The trimmed [text] if it differs from the [saved] one, otherwise `null`, which is not sent. */
        private fun changedOf(text: String, saved: String?): String? {
            val trimmed = text.trim()
            return trimmed.takeIf { it != saved.orEmpty() }
        }

        /** Makes the form of an existing profile. */
        companion object {
            /** The form filled with what [user] has now. */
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

    /** What the profile screen shows. */
    @Immutable
    data class UiState(
        /** The shown user, `null` until loaded. */
        val user: User? = null,
        /** The avatar of [user] for the header, built with the user. */
        val avatar: AvatarUi? = null,
        /** The line under the name of [user]: `@jane • Oslo`. */
        val userSubtitle: String = String.Empty,
        /** The counters of the own photos. */
        val statistics: Statistics? = null,
        /** The list under the header. */
        val selectedTab: Tab = Tab.Photos,
        /** The orientation chips. */
        val orientations: List<PhotoOrientationUi> = PhotoOrientationUi.entries,
        /** Orientation of the shown photos; `null` shows all of them. */
        val orientation: PhotoOrientation? = null,
        /** The chips of the order. */
        val orders: List<UserPhotosOrderUi> = UserPhotosOrderUi.entries,
        /** The backend sorts by the date too when it is not told the order. */
        val order: UserPhotosOrder = UserPhotosOrder.Latest,
        /** The profile is being loaded. */
        val isLoading: Boolean = true,
        /** Failure of the profile load; the screen picks its text by the type and shows the code. */
        val error: ResponseError? = null,

        /** The profile is the signed-in user's own: it can be edited and photos can be uploaded. */
        val isOwn: Boolean = false,

        /** The profile form while it is open, `null` while it is closed. */
        val editForm: EditForm? = null,
        /** The change of the profile is on its way. */
        val isSaving: Boolean = false,
        /** The picture quality of the cards. */
        val listImageQuality: ImageQuality = UserSettings.Default.listImageQuality,
        /** Lists with a pressed "Try again" on a failed refresh, until they repeat ([UiEvent.ListRefreshError]). */
        val listRetries: Set<Long> = emptySet()
    ) : BaseContract.UiState

    /** What the user does on the profile screen. */
    sealed interface UiEvent : BaseContract.UiEvent {
        /** Loads the profile again after a failure. */
        data object Retry : UiEvent

        /** Shows another list under the header. */
        data class SelectTab(val tab: Tab) : UiEvent

        /** A tap on an orientation chip: chooses it, or clears the choice when it is the chosen one. */
        data class ToggleOrientation(val orientation: PhotoOrientation) : UiEvent

        /** A tap on a chip of the order. */
        data class SelectOrder(val order: UserPhotosOrder) : UiEvent

        /** A tap on a collection. */
        data class OpenCollection(val collectionId: String) : UiEvent

        /** A tap on a photo. */
        data class OpenPhoto(val photoId: String) : UiEvent

        /** Opens the upload page of the photo service. */
        data object Upload : UiEvent

        /** Opens the form of the profile. */
        data object ShowEdit : UiEvent

        /** Closes the form without saving. */
        data object HideEdit : UiEvent

        /** A text typed into one field of the form. */
        data class UpdateEditField(val field: EditField, val value: String) : UiEvent

        /** Saves the form. */
        data object SaveEdit : UiEvent

        /** The refresh of a list on screen failed over shown items, or its failure is over (`null`). */
        data class ListRefreshError(val listKey: Long, val error: ResponseError?, val hasItems: Boolean) : UiEvent

        /** The failed list repeated itself after "Try again". */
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

/** A profile: the header over the photos or the collections and, on the own one, the form of its change. */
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
                level = GlassLevel.Floating,
                onClick = { component.obtainBaseEvent(UiEvent.NavigateBack) }
            )
        }
    }

    uiState.editForm?.let { form ->
        ScreenOverlay {
            ProfileEditOverlay(
                isSheet = isSheet,
                form = form,
                isSaving = uiState.isSaving,
                obtainEvent = obtainEvent
            )
        }
    }
}