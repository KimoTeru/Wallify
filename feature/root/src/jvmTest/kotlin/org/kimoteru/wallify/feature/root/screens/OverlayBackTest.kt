package org.kimoteru.wallify.feature.root.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.NavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import kotlin.test.Test
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.core.presentation.photo.UserCardUi
import org.kimoteru.wallify.core.presentation.topic.TopicCardUi
import org.kimoteru.wallify.feature.feed.presentation.components.FeedComponent
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedUi
import org.kimoteru.wallify.feature.profile.presentation.components.ProfileComponent
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileUi

/** "Back" (on Desktop the window sends the Esc key as it) closes the open sheet or dialog, not the screen. */
@OptIn(ExperimentalTestApi::class)
class OverlayBackTest {

    private val events = RecordedEvents()
    private val backKey = BackKey()

    @Test
    fun backClosesTheFilters() = screenTest(screen = { WithBackKey { Filters() } }) {
        waitForIdle()

        backKey.press()
        waitForIdle()

        events.assertNext(FeedContract.UiEvent.HideFilters)
    }

    @Test
    fun backClosesTheProfileForm() = screenTest(screen = { WithBackKey { ProfileForm() } }) {
        waitForIdle()

        backKey.press()
        waitForIdle()

        events.assertNext(ProfileContract.UiEvent.HideEdit)
    }

    @Composable
    private fun WithBackKey(content: @Composable () -> Unit) {
        val owner = object : NavigationEventDispatcherOwner {
            override val navigationEventDispatcher = backKey.dispatcher
        }

        CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides owner, content = content)
    }

    @Composable
    private fun Filters() = FeedUi(
        component = object : FeedComponent {
            override val canNavigateBack = false
            override val photos = loaded(card("p1", "Kim"))
            override val collections = loaded<CollectionCardUi>()
            override val users = loaded<UserCardUi>()
            override val topics = loaded<TopicCardUi>()
            override val showcase = loaded<CollectionCardUi>()

            @Composable
            override fun getUiState() = FeedContract.UiState(isFiltersVisible = true)

            override fun obtainUiEvent(event: FeedContract.UiEvent) {
                if (event !is FeedContract.UiEvent.ListRefreshError) events.add(event)
            }
        }
    )

    @Composable
    private fun ProfileForm() = ProfileUi(
        component = object : ProfileComponent {
            override val canNavigateBack = false
            override val photos = loaded(card("p1", "Kim"))
            override val collections = loaded<CollectionCardUi>()

            @Composable
            override fun getUiState() = ProfileContract.UiState(editForm = ProfileContract.EditForm.of(user()))

            override fun obtainUiEvent(event: ProfileContract.UiEvent) {
                if (event !is ProfileContract.UiEvent.ListRefreshError) events.add(event)
            }
        }
    )

    private class BackKey : NavigationEventInput() {
        val dispatcher = NavigationEventDispatcher().also { it.addInput(this) }

        fun press() = dispatchOnBackCompleted()
    }
}