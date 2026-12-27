package org.kimoteru.wallify.feature.main.presentation.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.arkivanov.decompose.extensions.compose.stack.Children
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.ui.adaptive.WindowType
import org.kimoteru.wallify.core.designsystem.ui.adaptive.navigationPadding
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberWindowType
import org.kimoteru.wallify.core.designsystem.ui.click.onPressOrScroll
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassNavItem
import org.kimoteru.wallify.core.designsystem.ui.glass.LocalDockSqueeze
import org.kimoteru.wallify.core.designsystem.ui.glass.LocalNavigationPadding
import org.kimoteru.wallify.core.designsystem.ui.glass.rememberDockScroll
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.presentation.base.BaseContract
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
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.UiEvent
import org.kimoteru.wallify.feature.main.presentation.ui.utils.LastPress
import org.kimoteru.wallify.feature.main.presentation.ui.utils.MainDock
import org.kimoteru.wallify.feature.main.presentation.ui.utils.MainRail
import org.kimoteru.wallify.feature.main.presentation.ui.utils.rememberTabTransition
import org.kimoteru.wallify.feature.main.presentation.ui.utils.remembersPress
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileUi
import org.kimoteru.wallify.feature.random.presentation.ui.RandomUi
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsUi
import org.kimoteru.wallify.feature.topics.presentation.ui.TopicsUi

object MainGraphContract {
    enum class Tab(
        val icon: ImageVector,
        val label: StringResource
    ) {
        Feed(AppIcons.GridView, Res.string.nav_feed),
        Topics(AppIcons.AutoAwesome, Res.string.nav_topics),
        Collections(AppIcons.BookmarkBorder, Res.string.nav_collections),
        Random(AppIcons.Shuffle, Res.string.nav_random),
        Studio(AppIcons.Camera, Res.string.nav_studio),
        Settings(AppIcons.Settings, Res.string.nav_settings)
    }

    @Immutable
    data class UiState(
        val tabs: List<Tab> = Tab.entries,
        /** The tab on screen; the stack of the tabs reports it, the start one is the feed. */
        val selectedTab: Tab = Tab.Feed,
        /** The rail of a wide window shows every tab; folded it is one button, so it covers no photos. */
        val isRailExpanded: Boolean = false
    ) : BaseContract.UiState

    sealed interface UiEvent : BaseContract.UiEvent {
        data class SelectTab(val tab: Tab) : UiEvent
        data class ChangeRailExpansion(val isExpanded: Boolean) : UiEvent
    }
}

/**
 * The main navigation of the signed-in user, which adapts to the window: a floating dock on phones, a button in the
 * corner that opens into a rail on tablets and desktops. The photos take the whole window and go on under both;
 * the end of a list reads the room the navigation takes from [LocalNavigationPadding] and stays clear of it.
 */
@Composable
fun MainGraphUi(
    modifier: Modifier = Modifier,
    component: MainGraphComponent
) {
    val windowType = rememberWindowType()
    val uiState = component.getUiState()
    val obtainEvent = component::obtainUiEvent

    val items = uiState.tabs.map { tab -> GlassNavItem(tab.icon, stringResource(tab.label)) }
    val selectedIndex = uiState.tabs.indexOf(uiState.selectedTab)
    val lastPress = remember { LastPress() }
    val dockScroll = rememberDockScroll()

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
                animation = rememberTabTransition(lastPress),
                modifier = Modifier
                    .fillMaxSize()
                    .onPressOrScroll(isEnabled = uiState.isRailExpanded) {
                        obtainEvent(UiEvent.ChangeRailExpansion(isExpanded = false))
                    }
                    .nestedScroll(dockScroll)
            ) { child ->
                // The feed tells it itself, when its photos are here; the app may be restored on another tab.
                if (child.instance !is Child.Feed) ReportContentShown { true }

                when (val instance = child.instance) {
                    is Child.Feed -> FeedUi(component = instance.component)
                    is Child.Topics -> TopicsUi(component = instance.component)
                    is Child.Collections -> CollectionsUi(component = instance.component)
                    is Child.Random -> RandomUi(component = instance.component)
                    is Child.Studio -> ProfileUi(component = instance.component)
                    is Child.Settings -> SettingsUi(component = instance.component)
                }
            }

            if (windowType == WindowType.Compact) {
                MainDock(
                    modifier = Modifier.align(Alignment.BottomCenter),
                    scroll = dockScroll,
                    items = items,
                    selectedIndex = selectedIndex,
                    onSelect = { index -> obtainEvent(UiEvent.SelectTab(uiState.tabs[index])) }
                )
            }

            MainRail(
                modifier = Modifier.align(Alignment.BottomStart),
                visible = windowType != WindowType.Compact,
                isExpanded = uiState.isRailExpanded,
                items = items,
                selectedIndex = selectedIndex,
                onExpansionChange = { obtainEvent(UiEvent.ChangeRailExpansion(isExpanded = it)) },
                onSelect = { index -> obtainEvent(UiEvent.SelectTab(uiState.tabs[index])) }
            )
        }
    }
}