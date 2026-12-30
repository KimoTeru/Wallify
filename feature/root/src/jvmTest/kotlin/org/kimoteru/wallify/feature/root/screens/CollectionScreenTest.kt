package org.kimoteru.wallify.feature.root.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import kotlin.test.Test
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.core.presentation.photo.AvatarUi
import org.kimoteru.wallify.feature.collections.presentation.components.CollectionComponent
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.Tab
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.UiEvent
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.UiState
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionForm
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionUi

/** One collection of the signed-in user: its photos, change and removal. */
@OptIn(ExperimentalTestApi::class)
class CollectionScreenTest {

    private val events = RecordedEvents()

    @Test
    fun controlsOfTheOwnCollectionSendTheirEvents() = screenTest(screen = { Collection(Own) }) {
        press("Kim")
        events.assertNext(UiEvent.OpenPhoto("p1"))

        press("Similar")
        events.assertNext(UiEvent.SelectTab(Tab.Related))

        press("Edit collection")
        events.assertNext(UiEvent.ShowEdit)

        press("Delete collection")
        events.assertNext(UiEvent.ShowDelete)

        press("Back")
        events.assertNext(BaseContract.UiEvent.NavigateBack)
    }

    @Test
    fun removalIsAskedForBeforeItHappens() = screenTest(screen = { Collection(Own.copy(isVisibleDelete = true)) }) {
        onNodeWithText("Delete this collection?").assertIsDisplayed()

        press("Delete collection", index = 1)

        events.assertNext(UiEvent.Delete)
    }

    @Test
    fun cancelledRemovalClosesTheQuestion() = screenTest(screen = { Collection(Own.copy(isVisibleDelete = true)) }) {
        press("Cancel")

        events.assertNext(UiEvent.HideDelete)
    }

    @Test
    fun formWithoutATitleCannotBeSaved() = screenTest(
        screen = { Collection(Own.copy(form = CollectionForm(title = ""))) }
    ) {
        control("Save").assertIsNotEnabled()
    }

    @Test
    fun filledFormIsSaved() = screenTest(screen = { Collection(Own.copy(form = CollectionForm(title = "Sea"))) }) {
        press("Save")

        events.assertNext(UiEvent.SaveEdit)
    }

    @Test
    fun similarCollectionOpens() = screenTest(
        screen = { Collection(Related.copy(related = listOf(collectionCard("8", "Ocean")))) }
    ) {
        press("Ocean")
        events.assertNext(UiEvent.OpenCollection("8"))

        press("Jane Example")
        events.assertNext(UiEvent.OpenAuthor)
    }

    @Test
    fun similarCollectionsTellThatThereAreNoneOrThatTheyFailed() {
        screenTest(screen = { Collection(Related) }) {
            onNodeWithText("No similar collections").assertIsDisplayed()
        }
        screenTest(screen = { Collection(Related.copy(isRelatedLoading = true)) }) {
            onNodeWithText("No similar collections").assertDoesNotExist()
        }
        screenTest(screen = { Collection(Related.copy(relatedError = ServerError)) }) {
            press("Try again")
            events.assertNext(UiEvent.RetryRelated)
        }
    }

    @Test
    fun failedCollectionIsRepeated() = screenTest(
        screen = { Collection(UiState(isLoading = false, error = ServerError)) }
    ) {
        press("Try again")

        events.assertNext(UiEvent.Retry)
    }

    @Test
    fun privateCollectionSaysSoWithItsDescription() = screenTest(
        screen = {
            Collection(Own.copy(collection = Own.collection?.copy(isPrivate = true, description = "Only the sea")))
        }
    ) {
        listOf("Private", "Only the sea").forEach { onNodeWithText(it).assertIsDisplayed() }
    }

    @Composable
    private fun Collection(state: UiState) = CollectionUi(
        component = object : CollectionComponent {
            override val photos = loaded(card("p1", "Kim"))

            @Composable
            override fun getUiState() = state

            override fun obtainUiEvent(event: UiEvent) {
                if (event !is UiEvent.ListRefreshError) events.add(event)
            }

            override fun obtainBaseEvent(baseEvent: BaseContract.UiEvent) = events.add(baseEvent)
        }
    )

    private companion object {
        val Own = UiState(
            collection = collection("7", "Sea").copy(user = user()),
            author = AvatarUi(name = "Jane Example", initials = "J", imageUrl = null),
            currentUserId = user().id,
            isLoading = false
        )
        val Related = Own.copy(selectedTab = Tab.Related, isRelatedLoading = false)
    }
}