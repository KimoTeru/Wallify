package org.kimoteru.wallify.feature.root.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasTextExactly
import androidx.compose.ui.test.performTextInput
import kotlin.test.Test
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.core.presentation.photo.toAvatarUi
import org.kimoteru.wallify.feature.profile.presentation.components.ProfileComponent
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.EditField
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.EditForm
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.Tab
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.UiEvent
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.UiState
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileUi

@OptIn(ExperimentalTestApi::class)
class ProfileScreenTest {

    private val events = RecordedEvents()

    @Test
    fun ownProfileIsEditedAndItsTabsSwitch() = screenTest(screen = { Profile(OwnState) }) {
        press("Edit profile")
        press("Upload photo")
        press("Collections")
        press("Kim")

        events.assertNext(
            UiEvent.ShowEdit,
            UiEvent.Upload,
            UiEvent.SelectTab(Tab.Collections),
            UiEvent.OpenPhoto(card("p1", "Kim"))
        )
    }

    @Test
    fun collectionOfAnotherUserOpensAndTheScreenIsLeft() = screenTest(
        screen = { Profile(OwnState.copy(isOwn = false, selectedTab = Tab.Collections), canNavigateBack = true) }
    ) {
        control("Edit profile").assertDoesNotExist()

        press("Sea")
        press("Back")

        events.assertNext(UiEvent.OpenCollection("7"), BaseContract.UiEvent.NavigateBack)
    }

    @Test
    fun failedProfileIsRepeated() = screenTest(
        screen = { Profile(UiState(isLoading = false, error = ServerError)) }
    ) {
        press("Try again")

        events.assertNext(UiEvent.Retry)
    }

    @Test
    fun everyFieldOfTheFormIsNamedAndTyped() {
        var form by mutableStateOf(EmptyForm)

        screenTest(
            window = TestWindow.Tablet,
            height = 1400f,
            screen = {
                Profile(
                    state = OwnState.copy(editForm = form),
                    onChange = { change -> form = form.with(change.field, change.value) }
                )
            }
        ) {
            mapOf(
                "Username" to EditField.Username,
                "First name" to EditField.FirstName,
                "Last name" to EditField.LastName,
                "Email" to EditField.Email,
                "Website" to EditField.Portfolio,
                "Location" to EditField.Location,
                "Instagram username" to EditField.Instagram,
                "About you" to EditField.Bio
            ).forEach { (label, field) ->
                // Exactly this label: "username" is a part of the name of another field.
                onNode(hasSetTextAction() and hasTextExactly(label, includeEditableText = false))
                    .performTextInput("x")
                waitForIdle()

                events.assertNext(UiEvent.UpdateEditField(field, "x"))
            }
        }
    }

    @Test
    fun formIsSaved() = screenTest(
        screen = { Profile(OwnState.copy(editForm = EmptyForm.copy(username = "jane"))) }
    ) {
        press("Save")

        events.assertNext(UiEvent.SaveEdit)
    }

    @Test
    fun formWithoutAUsernameCannotBeSaved() = screenTest(
        screen = { Profile(OwnState.copy(editForm = EmptyForm)) }
    ) {
        control("Save").assertIsNotEnabled()
    }

    @Test
    fun formIsLockedWhileItIsSaved() = screenTest(
        screen = { Profile(OwnState.copy(editForm = EmptyForm.copy(username = "jane"), isSaving = true)) }
    ) {
        control("Save").assertIsNotEnabled()
        onNode(hasSetTextAction() and hasText("FIRST NAME")).assertDoesNotExist()
    }

    @Test
    fun formIsClosed() = screenTest(screen = { Profile(OwnState.copy(editForm = EmptyForm)) }) {
        press("Close")

        events.assertNext(UiEvent.HideEdit)
    }

    @Composable
    private fun Profile(
        state: UiState,
        canNavigateBack: Boolean = false,
        onChange: (UiEvent.UpdateEditField) -> Unit = {}
    ) {
        ProfileUi(
            component = object : ProfileComponent {
                override val canNavigateBack = canNavigateBack
                override val photos = loaded(card("p1", "Kim"))
                override val collections = loaded(collectionCard("7", "Sea"))

                @Composable
                override fun getUiState(): UiState = state

                override fun obtainUiEvent(event: UiEvent) {
                    // The lists report their state by themselves, nobody pressed that.
                    if (event !is UiEvent.ListRefreshError) events.add(event)
                    if (event is UiEvent.UpdateEditField) onChange(event)
                }

                override fun obtainBaseEvent(baseEvent: BaseContract.UiEvent) = events.add(baseEvent)
            }
        )
    }

    private companion object {
        val OwnState = UiState(
            user = user(),
            avatar = user().toAvatarUi(imageUrl = null),
            userSubtitle = "@jane • Oslo",
            isLoading = false,
            isOwn = true
        )
        val EmptyForm = EditForm(
            username = "",
            firstName = "",
            lastName = "",
            email = "",
            portfolio = "",
            location = "",
            bio = "",
            instagram = ""
        )
    }
}