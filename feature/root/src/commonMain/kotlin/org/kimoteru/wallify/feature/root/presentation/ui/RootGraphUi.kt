package org.kimoteru.wallify.feature.root.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppMotion
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLook
import org.kimoteru.wallify.core.designsystem.ui.haptic.HapticLook
import org.kimoteru.wallify.core.model.settings.SupportedLanguages
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.core.presentation.commands.AppCommand
import org.kimoteru.wallify.core.presentation.commands.CommandHandler
import org.kimoteru.wallify.core.presentation.commands.LocalAppCommands
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.presentation.ui.NotifierManagerContract
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.presentation.ui.NotifierManagerUi
import org.kimoteru.wallify.core.presentation.photo.PhotoFlight
import org.kimoteru.wallify.core.presentation.settings.AnimationSpeedUi
import org.kimoteru.wallify.core.presentation.settings.PhotoLayoutUi
import org.kimoteru.wallify.core.presentation.settings.ScreenLayoutUi
import org.kimoteru.wallify.core.presentation.settings.ThemeModeUi
import org.kimoteru.wallify.core.presentation.ui.ContentShown
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.Tab
import org.kimoteru.wallify.feature.root.presentation.components.RootGraphComponent
import org.kimoteru.wallify.feature.root.presentation.components.RootGraphComponent.Child
import org.kimoteru.wallify.feature.root.presentation.ui.RootGraphContract.UiEvent
import org.kimoteru.wallify.feature.root.presentation.ui.utils.RootScreens
import org.kimoteru.wallify.feature.root.presentation.ui.utils.command
import org.kimoteru.wallify.feature.splash.presentation.ui.SplashCover

object RootGraphContract {

    @Immutable
    data class UiState(
        val hasSystemFrame: Boolean = false,

        val hasCommandKey: Boolean = false,

        val hasSystemSplash: Boolean = false,

        val notifierManagerState: NotifierManagerContract.UiState = NotifierManagerContract.UiState(),

        val themeMode: ThemeModeUi = ThemeModeUi.System,

        val glassLook: GlassLook = GlassLook(),

        val animationSpeed: AnimationSpeedUi = AnimationSpeedUi.Normal,

        val motion: AppMotion = AppMotion(),

        val haptics: HapticLook = HapticLook(),

        val photoLayout: PhotoLayoutUi = PhotoLayoutUi.Masonry,

        /** `null` to count the columns by the width. */
        val photoColumns: Int? = null,

        val screenLayout: ScreenLayoutUi = ScreenLayoutUi.Auto,

        /** One of [SupportedLanguages]. */
        val languageTag: String = SupportedLanguages.first().tag,

        /** Until then the values above are defaults. */
        val isSettingsLoaded: Boolean = false
    ) : BaseContract.UiState

    sealed interface UiEvent : BaseContract.UiEvent {

        data class NotifierManagerEvent(val event: NotifierManagerContract.UiEvent) : UiEvent

        data class OpenTab(val tab: Tab) : UiEvent

        data object OpenDownloads : UiEvent

        data object LanguageApplied : UiEvent
    }
}

/**
 * Every screen has its own `BlurHost`: during a transition two screens are drawn, and with one blur state for the whole
 * stack the sheet of the leaving screen would blur the arriving one.
 */
@Composable
fun RootGraphUi(
    modifier: Modifier = Modifier,
    component: RootGraphComponent
) {
    val appColor = AppTheme.color

    val uiState = component.getUiState()
    val obtainEvent = component::obtainUiEvent
    val flight = remember { PhotoFlight() }
    val content = remember { ContentShown() }
    val stack by component.stack.subscribeAsState()
    // An app restored past the splash has nothing to cover.
    val hasStartedWithSplash = rememberSaveable { component.stack.value.active.instance is Child.Splash }

    val commands = LocalAppCommands.current

    // Before the screens: a screen opened later goes first in a command they both have.
    CommandHandler {
        if (stack.items.first().instance is Child.Main) {
            Tab.entries.forEach { tab -> on(tab.command) { obtainEvent(UiEvent.OpenTab(tab)) } }
            // The search field is on the tab of the feed: it takes the focus as soon as the tab is open.
            on(AppCommand.Search) {
                commands?.runWhenOpened(AppCommand.Search)
                obtainEvent(UiEvent.OpenTab(Tab.Feed))
            }
            on(AppCommand.Downloads) { obtainEvent(UiEvent.OpenDownloads) }
        }

        if (stack.backStack.isNotEmpty()) on(AppCommand.Back) { component.onBackClicked() }
    }

    LaunchedEffect(uiState.isSettingsLoaded, uiState.languageTag) {
        if (uiState.isSettingsLoaded) obtainEvent(UiEvent.LanguageApplied)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(appColor.basic.background)
    ) {
        RootScreens(component = component, flight = flight, content = content)
    }

    val isCoverNeeded = hasStartedWithSplash && !uiState.hasSystemSplash && stack.active.instance !is Child.Splash

    if (isCoverNeeded) SplashCover(isContentShown = content.isShown)

    NotifierManagerUi(
        uiState = uiState.notifierManagerState,
        obtainUiEvent = { event -> obtainEvent(UiEvent.NotifierManagerEvent(event)) }
    )
}