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
import org.kimoteru.wallify.feature.root.presentation.ui.utils.RootCommands
import org.kimoteru.wallify.feature.root.presentation.ui.utils.RootScreens
import org.kimoteru.wallify.feature.splash.presentation.ui.SplashCover

/** State and events of the root screen. */
object RootGraphContract {

    /** What every screen of the app is drawn by, and the snackbar over them. */
    @Immutable
    data class UiState(
        /** The system draws the window buttons and the menu bar, the app does not. Known before the window opens. */
        val hasSystemFrame: Boolean = false,

        /** The commands are pressed with Cmd, not with Ctrl. */
        val hasCommandKey: Boolean = false,

        /** The splash belongs to the system: the app draws none over its first screen. */
        val hasSystemSplash: Boolean = false,

        /** The snackbar over every screen. */
        val notifierManagerState: NotifierManagerContract.UiState = NotifierManagerContract.UiState(),

        /** The color scheme chosen in the settings. */
        val themeMode: ThemeModeUi = ThemeModeUi.System,

        /** How the glass surfaces are drawn on this device. */
        val glassLook: GlassLook = GlassLook(),

        /** How fast the animations run. */
        val animationSpeed: AnimationSpeedUi = AnimationSpeedUi.Normal,

        /** The kinds of motion that are on. */
        val motion: AppMotion = AppMotion(),

        /** When and how the app vibrates. */
        val haptics: HapticLook = HapticLook(),

        /** The layout of the photo grids. */
        val photoLayout: PhotoLayoutUi = PhotoLayoutUi.Masonry,

        /** Columns of the photo grids, `null` to count them by the width. */
        val photoColumns: Int? = null,

        /** The layout of the screens: by the window or a chosen one. */
        val screenLayout: ScreenLayoutUi = ScreenLayoutUi.Auto,

        /** Language of the app, one of [SupportedLanguages]. */
        val languageTag: String = SupportedLanguages.first().tag,

        /** `false` until the saved settings are read; the values above are defaults until then. */
        val isSettingsLoaded: Boolean = false
    ) : BaseContract.UiState

    /** What the screen, the menu and the keys ask of the root. */
    sealed interface UiEvent : BaseContract.UiEvent {

        /** A press on the snackbar. */
        data class NotifierManagerEvent(val event: NotifierManagerContract.UiEvent) : UiEvent

        /** Opens [tab] of the main navigation from any screen. */
        data class OpenTab(val tab: Tab) : UiEvent

        /** Opens the list of the downloads from any screen. */
        data object OpenDownloads : UiEvent

        /** The saved language is on: the strings are now read in it. */
        data object LanguageApplied : UiEvent
    }
}

/**
 * The root screens with the transition between them and the snackbar over them. Every screen is its own `BlurHost`:
 * the screen is the blur source and its sheets and dialogs are drawn next to it (the Haze way: the state lives where
 * the source and its effects are). During a transition the leaving and the arriving screens are both on the stage, and
 * with one blur state for the whole stack the sheet of the leaving screen would blur the arriving one. Nothing above
 * the stack blurs it, so the stack is no blur source itself.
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

    RootCommands(component = component)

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