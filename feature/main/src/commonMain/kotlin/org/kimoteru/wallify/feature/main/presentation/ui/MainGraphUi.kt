package org.kimoteru.wallify.feature.main.presentation.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.arkivanov.decompose.extensions.compose.stack.Children
import org.jetbrains.compose.resources.StringResource
import org.kimoteru.wallify.core.designsystem.theme.icon.IconAutoAwesome
import org.kimoteru.wallify.core.designsystem.theme.icon.IconBookmarkBorder
import org.kimoteru.wallify.core.designsystem.theme.icon.IconCamera
import org.kimoteru.wallify.core.designsystem.theme.icon.IconGridView
import org.kimoteru.wallify.core.designsystem.theme.icon.IconSettings
import org.kimoteru.wallify.core.designsystem.theme.icon.IconShuffle
import org.kimoteru.wallify.core.designsystem.ui.adaptive.navigationPadding
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberWindowType
import org.kimoteru.wallify.core.designsystem.ui.click.onPressOrScroll
import org.kimoteru.wallify.core.designsystem.ui.glass.LocalDockSqueeze
import org.kimoteru.wallify.core.designsystem.ui.glass.LocalNavigationPadding
import org.kimoteru.wallify.core.designsystem.ui.glass.rememberDockScroll
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.core.presentation.commands.AppCommand
import org.kimoteru.wallify.core.presentation.commands.CommandHandler
import org.kimoteru.wallify.core.presentation.commands.LocalAppCommands
import org.kimoteru.wallify.core.presentation.ui.ReportContentShown
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.nav_collections
import org.kimoteru.wallify.core.resources.generated.resources.nav_feed
import org.kimoteru.wallify.core.resources.generated.resources.nav_random
import org.kimoteru.wallify.core.resources.generated.resources.nav_settings
import org.kimoteru.wallify.core.resources.generated.resources.nav_studio
import org.kimoteru.wallify.core.resources.generated.resources.nav_topics
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionsUi
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedUi
import org.kimoteru.wallify.feature.main.presentation.components.MainGraphComponent
import org.kimoteru.wallify.feature.main.presentation.components.MainGraphComponent.Child
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.Tab
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.UiEvent
import org.kimoteru.wallify.feature.main.presentation.ui.utils.LastPress
import org.kimoteru.wallify.feature.main.presentation.ui.utils.MainNavigation
import org.kimoteru.wallify.feature.main.presentation.ui.utils.command
import org.kimoteru.wallify.feature.main.presentation.ui.utils.rememberTabTransition
import org.kimoteru.wallify.feature.main.presentation.ui.utils.remembersPress
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileUi
import org.kimoteru.wallify.feature.random.presentation.ui.RandomUi
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsUi
import org.kimoteru.wallify.feature.topics.presentation.ui.TopicsUi

object MainGraphContract {

    enum class Tab(
        val icon: @Composable () -> Unit,
        val label: StringResource
    ) {
        Feed({ IconGridView() }, Res.string.nav_feed),
        Topics({ IconAutoAwesome() }, Res.string.nav_topics),
        Collections({ IconBookmarkBorder() }, Res.string.nav_collections),
        Random({ IconShuffle() }, Res.string.nav_random),
        Studio({ IconCamera() }, Res.string.nav_studio),
        Settings({ IconSettings() }, Res.string.nav_settings)
    }

    @Immutable
    data class UiState(
        val tabs: List<Tab> = Tab.entries,
        val selectedTab: Tab = Tab.Feed,
        /** Folded, the rail is one button and covers no photos. */
        val isRailExpanded: Boolean = false
    ) : BaseContract.UiState

    sealed interface UiEvent : BaseContract.UiEvent {
        data class SelectTab(val tab: Tab) : UiEvent
        data object OpenDownloads : UiEvent
        data class UpdateIsRailExpanded(val isExpanded: Boolean) : UiEvent
    }
}

/** The photos go on under the dock and the rail; a list keeps its end clear with [LocalNavigationPadding]. */
@Composable
fun MainGraphUi(
    modifier: Modifier = Modifier,
    component: MainGraphComponent
) {
    val windowType = rememberWindowType()
    val uiState = component.getUiState()
    val obtainEvent = component::obtainUiEvent

    val lastPress = remember { LastPress() }
    val dockScroll = rememberDockScroll()

    val commands = LocalAppCommands.current

    // Before the tabs: a tab goes first in a command they both have.
    CommandHandler {
        uiState.tabs.forEach { tab -> on(tab.command) { obtainEvent(UiEvent.SelectTab(tab)) } }
        on(AppCommand.Downloads) { obtainEvent(UiEvent.OpenDownloads) }
        // The search field is on the tab of the feed: it takes the focus as soon as the tab is open.
        on(AppCommand.Search) {
            commands?.runWhenOpened(AppCommand.Search)
            obtainEvent(UiEvent.SelectTab(Tab.Feed))
        }
    }

    // The scroll beside the rail is counted too: the dock of a window made narrow starts whole.
    LaunchedEffect(uiState.selectedTab, windowType) { dockScroll.expand() }

    // The screens mark their content as the blur source; the dock and the rail are its siblings here, so they frost
    // what is under them. Sheets of the screens (`ScreenOverlay`) are drawn by the root screen above all of it.
    // The screens are one `Children` at a fixed place of the tree, so a change of the window type keeps their state.
    CompositionLocalProvider(
        LocalNavigationPadding provides windowType.navigationPadding,
        LocalDockSqueeze provides { dockScroll.squeeze }
    ) {
        Box(modifier = modifier.fillMaxSize().remembersPress(lastPress)) {
            // The scroll of any list of the screens reaches the dock through nested scroll (the screens know
            // nothing about it); with the rail nobody reads it, so it is harmless there.
            Children(
                stack = component.stack,
                modifier = Modifier
                    .fillMaxSize()
                    .onPressOrScroll(isEnabled = uiState.isRailExpanded) {
                        obtainEvent(UiEvent.UpdateIsRailExpanded(isExpanded = false))
                    }
                    .nestedScroll(dockScroll),
                animation = rememberTabTransition(lastPress)
            ) { child ->
                // The feed tells it itself, when its photos are here; the app may be restored on another tab.
                if (child.instance !is Child.Feed) ReportContentShown()

                when (val screen = child.instance) {
                    is Child.Feed -> FeedUi(component = screen.component)
                    is Child.Topics -> TopicsUi(component = screen.component)
                    is Child.Collections -> CollectionsUi(component = screen.component)
                    is Child.Random -> RandomUi(component = screen.component)
                    is Child.Studio -> ProfileUi(component = screen.component)
                    is Child.Settings -> SettingsUi(component = screen.component)
                }
            }

            MainNavigation(
                windowType = windowType,
                uiState = uiState,
                dockScroll = dockScroll,
                obtainEvent = obtainEvent
            )
        }
    }
}