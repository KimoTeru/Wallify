package org.kimoteru.wallify.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppColors
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppDurationAnim
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppMotion
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppTypography
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalAlphas
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalBlurs
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalBorderWidths
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalColors
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalCorners
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalDurationAnim
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalElevations
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalGradients
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalMotion
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalPaddings
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalRatios
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalScales
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalSizes
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalTypography
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalZIndex
import org.kimoteru.wallify.core.designsystem.ui.adaptive.LocalWindowTypeOverride
import org.kimoteru.wallify.core.designsystem.ui.adaptive.WindowType
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLook
import org.kimoteru.wallify.core.designsystem.ui.glass.LocalGlassLook
import org.kimoteru.wallify.core.designsystem.ui.haptic.AppHaptics
import org.kimoteru.wallify.core.designsystem.ui.haptic.HapticLook
import org.kimoteru.wallify.core.designsystem.ui.haptic.LocalHaptics
import org.kimoteru.wallify.core.designsystem.ui.haptic.rememberHapticPlayer
import org.kimoteru.wallify.core.designsystem.ui.locale.ApplyAppLocale
import org.kimoteru.wallify.core.designsystem.ui.locale.LocalAppLocale
import org.kimoteru.wallify.core.designsystem.ui.photo.LocalPhotoGridColumns
import org.kimoteru.wallify.core.designsystem.ui.photo.LocalPhotoGridMode
import org.kimoteru.wallify.core.designsystem.ui.photo.PhotoGridMode
import org.kimoteru.wallify.core.designsystem.ui.pull_to_refresh.LocalRefreshRequests
import org.kimoteru.wallify.core.designsystem.ui.pull_to_refresh.RefreshRequests
import org.kimoteru.wallify.core.designsystem.ui.window.LocalWindowCaption
import org.kimoteru.wallify.core.designsystem.ui.window.WindowCaption

/**
 * The one global provider of the app: the tokens, the language ([languageTag], `null` keeps the default locale) and
 * the choices of the user on the whole app that the root passes in ([animationFactor] is the length of the transitions,
 * zero turns them off, [motion] is what of them is left on, [haptics] is the vibration, [glassLook] is the glass,
 * [refreshRequests] are the keys of the desktop window that refresh the list on screen, `null` where there are no such
 * keys, and [windowCaption] is the corner its buttons take). Nested providers are only for a part of the tree (a forced
 * scheme, the blur of a screen, the padding of the navigation).
 */
@Composable
fun AppTheme(
    animationFactor: Float = 1f,
    motion: AppMotion = AppMotion(),
    haptics: HapticLook = HapticLook(),
    isDarkTheme: Boolean = isSystemInDarkTheme(),
    languageTag: String? = null,
    glassLook: GlassLook = GlassLook(),
    photoGridMode: PhotoGridMode = PhotoGridMode.Masonry,
    photoGridColumns: Int? = null,
    windowTypeOverride: WindowType? = null,
    refreshRequests: RefreshRequests? = null,
    windowCaption: WindowCaption = WindowCaption(),
    content: @Composable () -> Unit
) {
    languageTag?.let {
        ApplyAppLocale(languageTag = it)
    }

    val colors = if (isDarkTheme) AppColors.DarkColors else AppColors.LightColors

    val durationAnim = remember(animationFactor) {
        AppDurationAnim().scaled(animationFactor)
    }

    val appHaptics = rememberAppHaptics(haptics)

    val fontFamily = rememberAppFontFamily()

    val typography = remember(colors, fontFamily) {
        AppTypography(colors.text.title, fontFamily)
    }

    CompositionLocalProvider(
        LocalColors provides colors,
        LocalGradients provides AppTheme.gradient,
        LocalTypography provides typography,
        LocalCorners provides AppTheme.corner,
        LocalPaddings provides AppTheme.padding,
        LocalDurationAnim provides durationAnim,
        LocalMotion provides motion,
        LocalHaptics provides appHaptics,
        LocalAlphas provides AppTheme.alpha,
        LocalBorderWidths provides AppTheme.borderWidth,
        LocalSizes provides AppTheme.size,
        LocalScales provides AppTheme.scale,
        LocalElevations provides AppTheme.elevation,
        LocalBlurs provides AppTheme.blur,
        LocalRatios provides AppTheme.ratio,
        LocalZIndex provides AppTheme.zIndex,
        LocalAppLocale provides languageTag,
        LocalGlassLook provides glassLook,
        LocalPhotoGridMode provides photoGridMode,
        LocalPhotoGridColumns provides photoGridColumns,
        LocalWindowTypeOverride provides windowTypeOverride,
        LocalRefreshRequests provides refreshRequests,
        LocalWindowCaption provides windowCaption
    ) {
        content()
    }
}

/** The vibration of the platform, narrowed to the strength and the kinds of [look]. */
@Composable
private fun rememberAppHaptics(look: HapticLook): AppHaptics {
    val player = rememberHapticPlayer()

    return remember(player, look) {
        AppHaptics(player = player, look = look)
    }
}

/** Gives a part of the tree the colors of the day, whatever the theme of the app. */
@Composable
fun LightAppTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalColors provides AppColors.LightColors) {
        content()
    }
}

/** Gives a part of the tree the colors of the night, whatever the theme of the app. */
@Composable
fun DarkAppTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalColors provides AppColors.DarkColors) {
        content()
    }
}