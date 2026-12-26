package org.kimoteru.wallify.feature.main.presentation.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.arkivanov.decompose.extensions.compose.stack.Children
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.adaptive.WindowType
import org.kimoteru.wallify.core.designsystem.ui.adaptive.navigationPadding
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberWindowType
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassDrawer
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassNavItem
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassRail
import org.kimoteru.wallify.core.designsystem.ui.glass.LocalNavigationPadding
import org.kimoteru.wallify.core.designsystem.ui.glass.rememberHideOnScrollConnection
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.app_name
import org.kimoteru.wallify.core.resources.generated.resources.nav_feed
import org.kimoteru.wallify.core.resources.generated.resources.nav_random
import org.kimoteru.wallify.core.resources.generated.resources.nav_settings
import org.kimoteru.wallify.core.resources.generated.resources.nav_studio
import org.kimoteru.wallify.core.resources.generated.resources.nav_topics
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedUi
import org.kimoteru.wallify.feature.main.presentation.components.MainGraphComponent
import org.kimoteru.wallify.feature.main.presentation.components.MainGraphComponent.Child
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.UiEvent
import org.kimoteru.wallify.feature.main.presentation.ui.utils.MainDock
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileUi
import org.kimoteru.wallify.feature.random.presentation.ui.RandomUi
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsUi
import org.kimoteru.wallify.feature.topics.presentation.ui.TopicsUi

object MainGraphContract {
    enum class Tab(
        val icon: ImageVector,
        val label: StringResource,
    ) {
        Feed(AppIcons.GridView, Res.string.nav_feed),
        Topics(AppIcons.AutoAwesome, Res.string.nav_topics),
        Random(AppIcons.Shuffle, Res.string.nav_random),
        Studio(AppIcons.Camera, Res.string.nav_studio),
        Settings(AppIcons.Settings, Res.string.nav_settings)
    }

    @Immutable
    data class UiState(
        val tabs: List<Tab> = Tab.entries,
        /** The tab on screen; the stack of the tabs reports it, the start one is the feed. */
        val selectedTab: Tab = Tab.Feed,
        /** Whether the floating navigation is shown; scrolling the screens hides it, a tab switch shows it. */
        val isNavigationVisible: Boolean = true,
    ) : BaseContract.UiState

    sealed interface UiEvent : BaseContract.UiEvent {
        data class SelectTab(val tab: Tab) : UiEvent
        data class ChangeNavigationVisibility(val isVisible: Boolean) : UiEvent
    }
}

/**
 * The main navigation of the signed-in user, which adapts to the window: a floating dock on phones, a floating
 * rail on tablets and a permanent drawer on large windows. The screens read the room it takes from
 * [LocalNavigationPadding], so their lists scroll under the dock and the rail.
 */
@Composable
fun MainGraphUi(
    modifier: Modifier = Modifier,
    component: MainGraphComponent
) {
    val appPadding = AppTheme.padding

    val windowType = rememberWindowType()
    val uiState = component.getUiState()
    val obtainEvent = component::obtainUiEvent

    val items = uiState.tabs.map { tab -> GlassNavItem(tab.icon, stringResource(tab.label)) }
    val selectedIndex = uiState.tabs.indexOf(uiState.selectedTab)

    // The screens mark their content as the blur source; the dock and the rail are its siblings here, so they frost
    // what is under them. Sheets of the screens (`ScreenOverlay`) are drawn by the root screen above all of it.
    // The screens are one `Children` at a fixed place of the tree, so a change of the window type keeps their state.
    CompositionLocalProvider(LocalNavigationPadding provides windowType.navigationPadding) {
        Row(modifier = modifier.fillMaxSize()) {
            if (windowType == WindowType.Expanded) {
                GlassDrawer(
                    modifier = Modifier
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(
                                WindowInsetsSides.Start + WindowInsetsSides.Top + WindowInsetsSides.Bottom
                            )
                        )
                        .padding(appPadding.medium),
                    title = stringResource(Res.string.app_name),
                    items = items,
                    selectedIndex = selectedIndex,
                    onSelect = { index ->
                        obtainEvent(UiEvent.SelectTab(uiState.tabs[index]))
                    }
                )
            }

            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                // The tabs switch at once, without a transition: each is the blur source of the dock, and Haze blurs
                // a source without the alpha of the layers around it, so a fade would show the old tab under it.
                // The scroll of any list of the screens reaches the dock through nested scroll (the screens know
                // nothing about it). The rail and the drawer stay, and a scroll beside them must not hide the dock of a
                // window made narrow later.
                Children(
                    stack = component.stack,
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(
                            rememberHideOnScrollConnection(
                                isVisible = uiState.isNavigationVisible,
                                onVisibilityChange = { isVisible ->
                                    if (windowType == WindowType.Compact) {
                                        obtainEvent(UiEvent.ChangeNavigationVisibility(isVisible))
                                    }
                                }
                            )
                        )
                ) { child ->
                    when (val instance = child.instance) {
                        is Child.Feed -> FeedUi(component = instance.component)
                        is Child.Topics -> TopicsUi(component = instance.component)
                        is Child.Random -> RandomUi(component = instance.component)
                        is Child.Studio -> ProfileUi(component = instance.component)
                        is Child.Settings -> SettingsUi(component = instance.component)
                    }
                }

                when (windowType) {
                    WindowType.Compact -> MainDock(
                        modifier = Modifier.align(Alignment.BottomCenter),
                        visible = uiState.isNavigationVisible,
                        items = items,
                        selectedIndex = selectedIndex,
                        onSelect = { index ->
                            obtainEvent(UiEvent.SelectTab(uiState.tabs[index]))
                        }
                    )

                    WindowType.Medium -> GlassRail(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start))
                            .padding(start = appPadding.medium),
                        items = items,
                        selectedIndex = selectedIndex,
                        onSelect = { index ->
                            obtainEvent(UiEvent.SelectTab(uiState.tabs[index]))
                        }
                    )

                    WindowType.Expanded -> Unit
                }
            }
        }
    }
}