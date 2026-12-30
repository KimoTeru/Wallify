package org.kimoteru.wallify.feature.main.presentation.components

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import org.kimoteru.wallify.core.presentation.base.BaseNavigationComponentCore
import org.kimoteru.wallify.core.presentation.base.BaseNavigationEvent
import org.kimoteru.wallify.core.presentation.base.BaseNavigationLogicCore
import org.kimoteru.wallify.feature.collections.presentation.components.CollectionsComponent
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

        class Feed(
            val component: FeedComponent
        ) : Child

        class Topics(
            val component: TopicsComponent
        ) : Child

        class Collections(
            val component: CollectionsComponent
        ) : Child

        class Random(
            val component: RandomComponent
        ) : Child

        class Studio(
            val component: ProfileComponent
        ) : Child

        class Settings(
            val component: SettingsComponent
        ) : Child
    }
}

fun MainGraphComponent.Child.toTab(): Tab = when (this) {
    is MainGraphComponent.Child.Feed -> Tab.Feed
    is MainGraphComponent.Child.Topics -> Tab.Topics
    is MainGraphComponent.Child.Collections -> Tab.Collections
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
            is UiEvent.UpdateIsRailExpanded -> updateIsRailExpanded(event.isExpanded)
        }
    }

    /** Called for every change of the stack, the back press and a switch from elsewhere included. */
    fun updateShownTab(tab: Tab) {
        updateSelectedTab(tab)
        updateIsRailExpanded(false)
    }

    private fun selectTab(tab: Tab) {
        updateIsRailExpanded(false)
        if (tab != uiState.value.selectedTab) navigate(MainGraphNavigationEvent.SelectTab(tab))
    }

    private fun updateSelectedTab(tab: Tab) {
        uiState.update { it.copy(selectedTab = tab) }
    }

    private fun updateIsRailExpanded(isExpanded: Boolean) {
        uiState.update { it.copy(isRailExpanded = isExpanded) }
    }
}

sealed interface MainGraphNavigationEvent : BaseNavigationEvent {

    data class SelectTab(
        val tab: Tab
    ) : MainGraphNavigationEvent
}