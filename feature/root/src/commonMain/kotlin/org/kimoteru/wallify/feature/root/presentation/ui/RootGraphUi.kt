package org.kimoteru.wallify.feature.root.presentation.ui

import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import com.arkivanov.decompose.extensions.compose.stack.Children
import com.arkivanov.decompose.extensions.compose.stack.animation.StackAnimation
import com.arkivanov.decompose.extensions.compose.stack.animation.fade
import com.arkivanov.decompose.extensions.compose.stack.animation.isBack
import com.arkivanov.decompose.extensions.compose.stack.animation.stackAnimation
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppMotion
import org.kimoteru.wallify.core.designsystem.ui.blur.BlurHost
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLook
import org.kimoteru.wallify.core.designsystem.ui.haptic.HapticLook
import org.kimoteru.wallify.core.model.settings.SupportedLanguages
import org.kimoteru.wallify.core.presentation.base.BaseContract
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
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.Tab
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphUi
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoUi
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileUi
import org.kimoteru.wallify.feature.root.presentation.components.RootGraphComponent
import org.kimoteru.wallify.feature.root.presentation.components.RootGraphComponent.Child
import org.kimoteru.wallify.feature.root.presentation.ui.RootGraphContract.UiEvent
import org.kimoteru.wallify.feature.root.presentation.ui.utils.RootCommands
import org.kimoteru.wallify.feature.root.presentation.ui.utils.photoTransition
import org.kimoteru.wallify.feature.root.presentation.ui.utils.screenTransition
import org.kimoteru.wallify.feature.splash.presentation.ui.SplashCover
import org.kimoteru.wallify.feature.splash.presentation.ui.SplashUi

object RootGraphContract {
    @Immutable
    data class UiState(
        /** The system draws the window buttons and the menu bar, the app does not. Known before the window opens. */
        val hasSystemFrame: Boolean = false,

        /** The commands are pressed with Cmd, not with Ctrl. */
        val hasCommandKey: Boolean = false,

        /** The splash belongs to the system: the app draws none over its first screen. */
        val hasSystemSplash: Boolean = false,

        val notifierManagerState: NotifierManagerContract.UiState = NotifierManagerContract.UiState(),
        val themeMode: ThemeModeUi = ThemeModeUi.System,
        val glassLook: GlassLook = GlassLook(),
        val animationSpeed: AnimationSpeedUi = AnimationSpeedUi.Normal,
        val motion: AppMotion = AppMotion(),
        val haptics: HapticLook = HapticLook(),
        val photoLayout: PhotoLayoutUi = PhotoLayoutUi.Masonry,
        val photoColumns: Int? = null,
        val screenLayout: ScreenLayoutUi = ScreenLayoutUi.Auto,

        /** Language of the app, one of [SupportedLanguages]. */
        val languageTag: String = SupportedLanguages.first().tag,

        /** `false` until the saved settings are read; the values above are defaults until then. */
        val isSettingsLoaded: Boolean = false
    ) : BaseContract.UiState

    sealed interface UiEvent : BaseContract.UiEvent {
        data class NotifierManagerEvent(val event: NotifierManagerContract.UiEvent) : UiEvent

        /** Opens [tab] of the main navigation from any screen. */
        data class OpenTab(val tab: Tab) : UiEvent
        data object OpenDownloads : UiEvent

        /** The saved language is on: the strings are now read in it. */
        data object LanguageApplied : UiEvent
    }
}

/**
 * The root screens with the transition between them. Every screen is its own [BlurHost]: the screen is the blur source
 * and its sheets and dialogs are drawn next to it (the Haze way: the state lives where the source and its effects
 * are). During a transition the leaving and the arriving screens are both on the stage, and with one blur state for
 * the whole stack the sheet of the leaving screen would blur the arriving one. Nothing above the stack blurs it, so
 * the stack is no blur source itself.
 */
@Composable
fun RootGraphUi(
    modifier: Modifier = Modifier,
    component: RootGraphComponent
) {
    val uiState = component.getUiState()
    val obtainUiEvent = component::obtainUiEvent

    val appColor = AppTheme.color

    val flight = remember { PhotoFlight() }
    val content = remember { ContentShown() }
    val stack by component.stack.subscribeAsState()
    // An app restored past the splash has nothing to cover.
    val hasStartedWithSplash = rememberSaveable { component.stack.value.active.instance is Child.Splash }

    RootCommands(component = component)

    LaunchedEffect(uiState.isSettingsLoaded, uiState.languageTag) {
        if (uiState.isSettingsLoaded) obtainUiEvent(UiEvent.LanguageApplied)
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
                if (child.instance !is Child.Splash && child.instance !is Child.Main) ReportContentShown { true }

                BlurHost(modifier = Modifier.fillMaxSize()) {
                    when (val instance = child.instance) {
                        is Child.Splash -> SplashUi(component = instance.component)
                        is Child.Main -> MainGraphUi(component = instance.component)
                        is Child.Search -> FeedUi(component = instance.component)
                        is Child.Photo -> PhotoUi(
                            component = instance.component,
                            openedCard = flight.card?.takeIf { it.id == instance.photoId }
                        )
                        is Child.Profile -> ProfileUi(component = instance.component)
                        is Child.Collection -> CollectionUi(component = instance.component)
                        is Child.Downloads -> DownloadsUi(component = instance.component)
                        is Child.Auth -> AuthUi(component = instance.component)
                    }
                }
            }
        }
    }

    if (hasStartedWithSplash && !uiState.hasSystemSplash && stack.active.instance !is Child.Splash) {
        SplashCover(isContentShown = content.isShown)
    }

    NotifierManagerUi(
        uiState = uiState.notifierManagerState,
        obtainUiEvent = { obtainUiEvent(UiEvent.NotifierManagerEvent(it)) }
    )
}

/**
 * A photo flies out of its card, every other screen slides in. The splash only fades: the first screen is where it
 * belongs from the start. Turned off, the screens change at once.
 */
@Composable
private fun rememberRootAnimation(flight: PhotoFlight): StackAnimation<Any, Child> {
    val appDurationAnim = AppTheme.durationAnim
    val appMotion = AppTheme.motion

    val windowInfo = LocalWindowInfo.current

    return remember(flight, appDurationAnim, appMotion, windowInfo) {
        stackAnimation { child, otherChild, direction ->
            val photoId = (child.instance as? Child.Photo)?.photoId
            // The list behind a flying photo moves with it; a screen opened over a photo does not.
            val flyingId = photoId ?: (otherChild.instance as? Child.Photo)?.photoId?.takeIf { direction.isBack }
            val isFlying = flyingId != null && flight.hasStart(photoId = flyingId, window = windowInfo.containerSize)
            val durationMillis = if (isFlying) appDurationAnim.medium else appDurationAnim.small
            val transitionMillis = if (appMotion.transitions) durationMillis else 0

            when {
                child.instance is Child.Splash || otherChild.instance is Child.Splash -> {
                    fade(animationSpec = tween(transitionMillis))
                }
                photoId != null -> photoTransition(isFlying = isFlying, durationMillis = transitionMillis)
                else -> screenTransition(durationMillis = transitionMillis, flight = flight.takeIf { isFlying })
            }
        }
    }
}