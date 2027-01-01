package org.kimoteru.wallify.feature.root.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import com.arkivanov.decompose.extensions.compose.stack.Children
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppMotion
import org.kimoteru.wallify.core.designsystem.ui.blur.BlurHost
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLook
import org.kimoteru.wallify.core.designsystem.ui.haptic.HapticLook
import org.kimoteru.wallify.core.model.settings.SupportedLanguages
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.core.presentation.commands.AppCommand
import org.kimoteru.wallify.core.presentation.commands.CommandHandler
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.presentation.ui.NotifierManagerContract
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.presentation.ui.NotifierManagerUi
import org.kimoteru.wallify.core.presentation.photo.LocalPhotoFlight
import org.kimoteru.wallify.core.presentation.photo.PhotoFlight
import org.kimoteru.wallify.core.presentation.settings.AnimationSpeedUi
import org.kimoteru.wallify.core.presentation.settings.PhotoLayoutUi
import org.kimoteru.wallify.core.presentation.settings.ScreenLayoutUi
import org.kimoteru.wallify.core.presentation.settings.ThemeModeUi
import org.kimoteru.wallify.core.presentation.ui.ContentShown
import org.kimoteru.wallify.core.presentation.ui.LocalContentShown
import org.kimoteru.wallify.core.presentation.ui.ReportContentShown
import org.kimoteru.wallify.feature.auth.presentation.ui.AuthUi
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionUi
import org.kimoteru.wallify.feature.downloads.presentation.ui.DownloadsUi
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedUi
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphUi
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoUi
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileUi
import org.kimoteru.wallify.feature.root.presentation.components.RootGraphComponent
import org.kimoteru.wallify.feature.root.presentation.components.RootGraphComponent.Child
import org.kimoteru.wallify.feature.root.presentation.ui.RootGraphContract.UiEvent
import org.kimoteru.wallify.feature.root.presentation.ui.utils.rememberRootAnimation
import org.kimoteru.wallify.feature.splash.presentation.ui.SplashCover
import org.kimoteru.wallify.feature.splash.presentation.ui.SplashUi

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

    // Before the screens: a screen opened later goes first in a command they both have.
    CommandHandler {
        if (stack.backStack.isNotEmpty()) on(AppCommand.Back) {
            component.onBackClicked()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(appColor.basic.background)
    ) {
        CompositionLocalProvider(LocalPhotoFlight provides flight, LocalContentShown provides content) {
            Children(
                stack = component.stack,
                modifier = Modifier.fillMaxSize(),
                animation = rememberRootAnimation(flight)
            ) { child ->
                // The feed of the main screen tells it itself, when its photos are here.
                if (child.instance !is Child.Splash && child.instance !is Child.Main) ReportContentShown()

                BlurHost(modifier = Modifier.fillMaxSize()) {
                    when (val screen = child.instance) {
                        is Child.Splash -> SplashUi(component = screen.component)
                        is Child.Main -> MainGraphUi(component = screen.component)
                        is Child.Search -> FeedUi(component = screen.component)
                        is Child.Photo -> PhotoUi(component = screen.component)
                        is Child.Profile -> ProfileUi(component = screen.component)
                        is Child.Collection -> CollectionUi(component = screen.component)
                        is Child.Downloads -> DownloadsUi(component = screen.component)
                        is Child.Auth -> AuthUi(component = screen.component)
                    }
                }
            }
        }
    }

    val isCoverNeeded = hasStartedWithSplash && !uiState.hasSystemSplash && stack.active.instance !is Child.Splash

    if (isCoverNeeded) SplashCover(isContentShown = content.isShown)

    NotifierManagerUi(
        uiState = uiState.notifierManagerState,
        obtainUiEvent = { event -> obtainEvent(UiEvent.NotifierManagerEvent(event)) }
    )
}