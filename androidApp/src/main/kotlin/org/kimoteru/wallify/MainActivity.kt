package org.kimoteru.wallify

import android.content.Intent
import android.content.res.Resources
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.window.SplashScreenView
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import com.arkivanov.decompose.defaultComponentContext
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.platform.managers.auth.AuthRedirectBus
import org.kimoteru.wallify.core.presentation.settings.ThemeModeUi
import org.kimoteru.wallify.core.presentation.settings.isDarkTheme
import org.kimoteru.wallify.feature.root.presentation.components.RootGraphComponent
import org.kimoteru.wallify.feature.root.presentation.components.RootGraphDefaultComponent
import org.kimoteru.wallify.feature.root.presentation.ui.RootGraphUi
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {

    private val authRedirectBus: AuthRedirectBus by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // No animation of the system: under its splash `SplashUi` already shows the same mark in the same place. A
        // restored app opens past `SplashUi`, so there the splash of the system fades by itself.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && savedInstanceState == null) {
            splashScreen.setOnExitAnimationListener(SplashScreenView::remove)
        }
        // The mark of `launch_window` is only for the time before the first frame.
        window.setBackgroundDrawableResource(R.color.launch_background)

        val rootComponent = RootGraphDefaultComponent(
            componentContext = defaultComponentContext(),
            finishApp = ::finishAffinity
        )

        setContent { App(rootComponent) }
    }

    /** The browser comes back with the sign-in result through the app link; `singleTask` delivers it here. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_VIEW) {
            intent.dataString?.let(authRedirectBus::publish)
        }
    }

    @Composable
    private fun App(rootComponent: RootGraphComponent) {
        val uiState = rootComponent.getUiState()
        val isDarkTheme = uiState.themeMode.isDarkTheme()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && uiState.isSettingsLoaded) {
            // For the next start: the system remembers it, but by itself knows only its own scheme, and a black splash
            // in front of a light feed is a flash.
            LaunchedEffect(uiState.themeMode) {
                splashScreen.setSplashScreenTheme(
                    when (uiState.themeMode) {
                        ThemeModeUi.System -> Resources.ID_NULL
                        ThemeModeUi.Day -> R.style.Theme_Wallify_Day
                        ThemeModeUi.Night -> R.style.Theme_Wallify_Night
                    }
                )
            }
        }

        SystemBarsEffect(isDarkTheme)

        AppTheme(
            isDarkTheme = isDarkTheme,
            languageTag = uiState.languageTag,
            animationFactor = uiState.animationSpeed.factor,
            motion = uiState.motion,
            haptics = uiState.haptics,
            glassLook = uiState.glassLook,
            photoGridMode = uiState.photoLayout.gridMode,
            photoGridColumns = uiState.photoColumns,
            windowTypeOverride = uiState.screenLayout.windowType
        ) {
            RootGraphUi(component = rootComponent)
        }
    }

    @Composable
    private fun SystemBarsEffect(isDarkTheme: Boolean) {
        DisposableEffect(isDarkTheme) {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { isDarkTheme },
                navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { isDarkTheme }
            )
            // `BlurHost` fades the content under the buttons itself; the system scrim over it would be a hard band.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = false
            }
            onDispose {}
        }
    }
}