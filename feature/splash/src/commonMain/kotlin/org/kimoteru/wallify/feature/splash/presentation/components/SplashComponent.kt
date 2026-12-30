package org.kimoteru.wallify.feature.splash.presentation.components

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.kimoteru.wallify.core.platform.managers.system.SystemFeatures
import org.kimoteru.wallify.core.presentation.base.BaseComponent
import org.kimoteru.wallify.core.presentation.base.BaseLogic
import org.kimoteru.wallify.core.presentation.base.BaseNavigationEvent
import org.kimoteru.wallify.feature.splash.presentation.ui.SplashContract.UiEvent
import org.kimoteru.wallify.feature.splash.presentation.ui.SplashContract.UiState
import org.koin.core.annotation.Factory

/** What the splash screen may ask of its component. */
interface SplashComponent : BaseComponent<UiState, UiEvent>

/** Tells the splash screen whether the system has shown its own splash, and goes on when the screen has ended. */
@Factory
class SplashLogic(
    systemFeatures: SystemFeatures
) : BaseLogic<UiState, UiEvent, SplashNavigationEvent>() {

    override val uiState: StateFlow<UiState>
        field = MutableStateFlow(UiState(hasSystemSplash = systemFeatures.hasSystemSplash))

    override fun obtainUiEvent(event: UiEvent) {
        when (event) {
            is UiEvent.EndAnimation -> navigate(SplashNavigationEvent.Next)
        }
    }
}

/** Where the splash screen goes. */
sealed interface SplashNavigationEvent : BaseNavigationEvent {

    /** Leaves the splash for the screen that follows it. */
    data object Next : SplashNavigationEvent
}