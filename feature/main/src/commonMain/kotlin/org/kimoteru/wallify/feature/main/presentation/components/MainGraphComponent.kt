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

/** The navigation over the tabs as its screen sees it: the stack of the tabs and the state of the dock and rail. */
interface MainGraphComponent : BaseNavigationComponentCore<UiState, UiEvent, MainGraphComponent.Child, Nothing> {

    /** The screen of one tab, held in the stack. */
    sealed interface Child : BaseNavigationComponentCore.BaseNavigationChild {

        /** The tab of the feed. */
        class Feed(
            /** The feed screen. */
            val component: FeedComponent
        ) : Child

        /** The tab of the curated topics. */
        class Topics(
            /** The topics screen. */
            val component: TopicsComponent
        ) : Child

        /** The tab of the collections. */
        class Collections(
            /** The collections screen. */
            val component: CollectionsComponent
        ) : Child

        /** The tab of the random photos. */
        class Random(
            /** The random screen. */
            val component: RandomComponent
        ) : Child

        /** The tab of the user's own profile. */
        class Studio(
            /** The profile screen of the signed-in user. */
            val component: ProfileComponent
        ) : Child

        /** The tab of the settings. */
        class Settings(
            /** The settings screen. */
            val component: SettingsComponent
        ) : Child
    }
}

/** The tab a screen of the stack belongs to, for the mark in the dock and the shape it opens in. */
fun MainGraphComponent.Child.toTab(): Tab = when (this) {
    is MainGraphComponent.Child.Feed -> Tab.Feed
    is MainGraphComponent.Child.Topics -> Tab.Topics
    is MainGraphComponent.Child.Collections -> Tab.Collections
    is MainGraphComponent.Child.Random -> Tab.Random
    is MainGraphComponent.Child.Studio -> Tab.Studio
    is MainGraphComponent.Child.Settings -> Tab.Settings
}

/** The tabs and whether the rail over them is open. */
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

    /**
     * The stack of the tabs shows [tab]: the back press or a switch from elsewhere changes it too. The rail folds back
     * into its button.
     */
    fun updateShownTab(tab: Tab) {
        updateSelectedTab(tab)
        updateIsRailExpanded(false)
    }

    /** A tap on the tab already on screen changes no tab, but still folds the rail. */
    private fun selectTab(tab: Tab) {
        updateIsRailExpanded(false)
        if (tab != uiState.value.selectedTab) navigate(MainGraphNavigationEvent.SelectTab(tab))
    }

    /** Marks [tab] in the dock and the rail. */
    private fun updateSelectedTab(tab: Tab) {
        uiState.update { it.copy(selectedTab = tab) }
    }

    /** Opens the rail or folds it into its button. */
    private fun updateIsRailExpanded(isExpanded: Boolean) {
        uiState.update { it.copy(isRailExpanded = isExpanded) }
    }
}

/** What the logic asks the component to do with the stack. */
sealed interface MainGraphNavigationEvent : BaseNavigationEvent {

    /** Brings the screen of [tab] to the front. */
    data class SelectTab(
        /** The tab to open. */
        val tab: Tab
    ) : MainGraphNavigationEvent
}