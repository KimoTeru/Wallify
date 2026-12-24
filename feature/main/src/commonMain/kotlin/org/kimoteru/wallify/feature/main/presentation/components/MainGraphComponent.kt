package org.kimoteru.wallify.feature.main.presentation.components

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import org.kimoteru.wallify.core.presentation.base.BaseNavigationComponentCore
import org.kimoteru.wallify.core.presentation.base.BaseNavigationEvent
import org.kimoteru.wallify.core.presentation.base.BaseNavigationLogicCore
import org.kimoteru.wallify.feature.feed.presentation.components.FeedComponent
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.Tab
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.UiEvent
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.UiState
import org.kimoteru.wallify.feature.profile.presentation.components.ProfileComponent
import org.kimoteru.wallify.feature.random.presentation.components.RandomComponent
import org.kimoteru.wallify.feature.settings.presentation.components.SettingsComponent
import org.kimoteru.wallify.feature.topics.presentation.components.TopicsComponent
import org.koin.core.annotation.Factory

interface MainGraphComponent : BaseNavigationComponentCore<UiState, UiEvent, MainGraphComponent.Child, Nothing> {
    sealed interface Child : BaseNavigationComponentCore.BaseNavigationChild {
        class Feed(val component: FeedComponent) : Child
        class Topics(val component: TopicsComponent) : Child
        class Random(val component: RandomComponent) : Child
        class Studio(val component: ProfileComponent) : Child
        class Settings(val component: SettingsComponent) : Child
    }
}

fun MainGraphComponent.Child.toTab(): Tab = when (this) {
    is MainGraphComponent.Child.Feed -> Tab.Feed
    is MainGraphComponent.Child.Topics -> Tab.Topics
    is MainGraphComponent.Child.Random -> Tab.Random
    is MainGraphComponent.Child.Studio -> Tab.Studio
    is MainGraphComponent.Child.Settings -> Tab.Settings
}

@Factory
class MainGraphLogic : BaseNavigationLogicCore<UiState, UiEvent, MainGraphNavigationEvent, Nothing>() {

    override val uiState: StateFlow<UiState>
        field = MutableStateFlow(UiState())

    override fun obtainUiEvent(event: UiEvent) {
        when (event) {
            is UiEvent.SelectTab -> selectTab(event.tab)
            is UiEvent.ChangeNavigationVisibility -> updateIsNavigationVisible(event.isVisible)
        }
    }

    /**
     * The stack of the tabs shows [tab]: the back press or a switch from elsewhere changes it too. The navigation
     * the previous tab hid while scrolling is shown again.
     */
    fun onTabShown(tab: Tab) {
        updateSelectedTab(tab)
        updateIsNavigationVisible(true)
    }

    /** A tap on the tab already on screen changes no tab, but still shows the navigation. */
    private fun selectTab(tab: Tab) {
        updateIsNavigationVisible(true)
        if (tab != uiState.value.selectedTab) navigate(MainGraphNavigationEvent.SelectTab(tab))
    }

    private fun updateSelectedTab(tab: Tab) {
        uiState.update { it.copy(selectedTab = tab) }
    }

    private fun updateIsNavigationVisible(isVisible: Boolean) {
        uiState.update { it.copy(isNavigationVisible = isVisible) }
    }
}

sealed interface MainGraphNavigationEvent : BaseNavigationEvent {
    data class SelectTab(val tab: Tab) : MainGraphNavigationEvent
}