package org.kimoteru.wallify.feature.root.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasTextExactly
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import kotlin.test.Test
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.core.presentation.photo.toAvatarUi
import org.kimoteru.wallify.feature.profile.presentation.components.ProfileComponent
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.CollectionCardUi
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
            UiEvent.OpenPhoto("p1")
        )
    }

    @Test
    fun collectionOfAnotherUserOpensAndTheScreenIsLeft() = screenTest(
        screen = { Profile(OwnState.copy(isOwn = false, selectedTab = Tab.Collections), canNavigateBack = true) }
    ) {
        onNodeWithText("Edit profile").assertDoesNotExist()

        press("Sea")
        press("Back")

        events.assertNext(UiEvent.OpenCollection(collection(7, "Sea")), BaseContract.UiEvent.NavigateBack)
    }

    @Test
    fun openedCollectionIsClosed() = screenTest(
        screen = { Profile(OwnState.copy(selectedTab = Tab.Collections, openedCollection = collection(7, "Sea"))) }
    ) {
        control("Collections").assertIsSelected()
        onNodeWithText("Sea").assertIsDisplayed()

        press("All collections")

        events.assertNext(UiEvent.CloseCollection)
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
                "USERNAME" to EditField.Username,
                "FIRST NAME" to EditField.FirstName,
                "LAST NAME" to EditField.LastName,
                "EMAIL" to EditField.Email,
                "WEBSITE" to EditField.Portfolio,
                "LOCATION" to EditField.Location,
                "INSTAGRAM USERNAME" to EditField.Instagram,
                "ABOUT YOU" to EditField.Bio
            ).forEach { (label, field) ->
                // Exactly this label: "USERNAME" is a part of the name of another field.
                onNode(hasSetTextAction() and hasTextExactly(label, includeEditableText = false))
                    .performTextInput("x")
                waitForIdle()

                events.assertNext(UiEvent.ChangeEditField(field, "x"))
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
        onChange: (UiEvent.ChangeEditField) -> Unit = {}
    ) {
        ProfileUi(
            component = object : ProfileComponent {
                override val canNavigateBack = canNavigateBack
                override val photos = loaded(card("p1", "Kim"))
                override val collectionPhotos = photos
                override val collections =
                    loaded(CollectionCardUi(collection = collection(7, "Sea"), coverUrl = null))

                @Composable
                override fun getUiState(): UiState = state

                override fun obtainUiEvent(event: UiEvent) {
                    // The lists report their state by themselves, nobody pressed that.
                    if (event !is UiEvent.ListRefreshError) events.add(event)
                    if (event is UiEvent.ChangeEditField) onChange(event)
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