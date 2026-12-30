package org.kimoteru.wallify

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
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
import org.kimoteru.wallify.core.presentation.settings.isDarkTheme
import org.kimoteru.wallify.feature.root.presentation.components.RootGraphComponent
import org.kimoteru.wallify.feature.root.presentation.components.RootGraphDefaultComponent
import org.kimoteru.wallify.feature.root.presentation.ui.RootGraphUi
import org.koin.android.ext.android.inject

/** The only activity of the Android app: hosts the root screen graph and takes the sign-in link back. */
class MainActivity : ComponentActivity() {

    /** Hands the address the browser came back with to the sign-in that waits for it. */
    private val authRedirectBus: AuthRedirectBus by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) keepSplashUntilContent()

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

    /** The app in the theme and layout chosen in the settings, with the splash and the system bars following it. */
    @Composable
    private fun App(rootComponent: RootGraphComponent) {
        val uiState = rootComponent.getUiState()
        val isDarkTheme = uiState.themeMode.isDarkTheme()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            LaunchedEffect(uiState.isSettingsLoaded, uiState.themeMode) {
                if (uiState.isSettingsLoaded) keepSplashTheme(uiState.themeMode)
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

    /** The system bars follow the scheme chosen in the app, not the one of the device. */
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