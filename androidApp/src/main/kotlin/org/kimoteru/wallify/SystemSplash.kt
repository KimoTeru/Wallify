package org.kimoteru.wallify

import android.content.res.Resources
import android.os.Build
import android.os.SystemClock
import android.view.animation.AccelerateDecelerateInterpolator
import android.window.SplashScreenView
import androidx.activity.ComponentActivity
import androidx.annotation.RequiresApi
import java.time.Duration
import java.time.Instant
import org.kimoteru.wallify.core.presentation.settings.ThemeModeUi
import org.kimoteru.wallify.core.presentation.ui.CONTENT_WAIT_MILLIS

/** The feed comes out from under the splash, the way screens replace each other in the app. */
private const val EXIT_MILLIS = 300L

/** The icon leaves a little faster than the background. */
private const val ICON_EXIT_MILLIS = 200L

/** The icon grows to this size while it fades. */
private const val ICON_EXIT_SCALE = 1.25f

/** The written mark is seen whole for a moment, however fast the feed is. */
private const val WRITTEN_MILLIS = 200L

/**
 * The system takes its splash away with the first frame of the app: in the middle of the animation of the icon and
 * before the feed has a photo. The splash stays until the mark is written and the first screen has its content
 * (`ReportContentShown`), so the heavy first frames of the feed are not seen.
 */
@RequiresApi(Build.VERSION_CODES.S)
internal fun ComponentActivity.keepSplashUntilContent() = splashScreen.setOnExitAnimationListener { splash ->
    val writtenAt = SystemClock.uptimeMillis() + splash.remainingAnimationMillis() + WRITTEN_MILLIS

    val leaveWhenReady = object : Runnable {
        override fun run() {
            val waited = SystemClock.uptimeMillis() - writtenAt
            val isReady = fullyDrawnReporter.isFullyDrawnReported || waited >= CONTENT_WAIT_MILLIS

            val canLeave = waited >= 0 && isReady

            if (canLeave) splash.leave() else splash.postOnAnimation(this)
        }
    }
    leaveWhenReady.run()
}

/**
 * The next splash comes in the scheme chosen in the app. The system knows only its own scheme, and a black splash in
 * front of a light feed is a flash. The system remembers the theme by itself.
 */
@RequiresApi(Build.VERSION_CODES.S)
internal fun ComponentActivity.keepSplashTheme(themeMode: ThemeModeUi) = splashScreen.setSplashScreenTheme(
    when (themeMode) {
        ThemeModeUi.System -> Resources.ID_NULL
        ThemeModeUi.Day -> R.style.Theme_Wallify_Day
        ThemeModeUi.Night -> R.style.Theme_Wallify_Night
    }
)

/** How long the animation of the splash icon still runs, so that it is not cut off; 0 without an animation. */
@RequiresApi(Build.VERSION_CODES.S)
private fun SplashScreenView.remainingAnimationMillis(): Long {
    val start = iconAnimationStart ?: return 0L
    val duration = iconAnimationDuration ?: return 0L

    return (duration - Duration.between(start, Instant.now())).toMillis().coerceIn(0L, duration.toMillis())
}

/** Fades the splash away over the first screen and removes it. */
@RequiresApi(Build.VERSION_CODES.S)
private fun SplashScreenView.leave() {
    // The animated icon has a surface of its own over the view: it does not fade with the view and would be cut off.
    iconView?.animate()
        ?.alpha(0f)
        ?.scaleX(ICON_EXIT_SCALE)
        ?.scaleY(ICON_EXIT_SCALE)
        ?.setDuration(ICON_EXIT_MILLIS)

    animate()
        .alpha(0f)
        .setDuration(EXIT_MILLIS)
        .setInterpolator(AccelerateDecelerateInterpolator())
        .withLayer()
        .withEndAction(::remove)
}