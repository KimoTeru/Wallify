package org.kimoteru.wallify.feature.settings.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberIsShortWindow
import org.kimoteru.wallify.core.designsystem.ui.glass.FloatingBarScreen
import org.kimoteru.wallify.core.designsystem.ui.glass.rememberScreenPadding
import org.kimoteru.wallify.core.designsystem.ui.glass.scrolledPx
import org.kimoteru.wallify.core.designsystem.ui.top_bar.DefaultTopBar
import org.kimoteru.wallify.core.model.settings.AppLanguage
import org.kimoteru.wallify.core.model.settings.GlassSettings
import org.kimoteru.wallify.core.model.settings.HapticSettings
import org.kimoteru.wallify.core.model.settings.MotionSettings
import org.kimoteru.wallify.core.model.settings.SupportedLanguages
import org.kimoteru.wallify.core.model.stats.EndpointStat
import org.kimoteru.wallify.core.model.stats.RateLimit
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.core.presentation.photo.AvatarUi
import org.kimoteru.wallify.core.presentation.settings.AnimationSpeedUi
import org.kimoteru.wallify.core.presentation.settings.GlassModeUi
import org.kimoteru.wallify.core.presentation.settings.GlassParameterUi
import org.kimoteru.wallify.core.presentation.settings.GraphicsModeUi
import org.kimoteru.wallify.core.presentation.settings.HapticKindUi
import org.kimoteru.wallify.core.presentation.settings.HapticStrengthUi
import org.kimoteru.wallify.core.presentation.settings.ImageQualityUi
import org.kimoteru.wallify.core.presentation.settings.MotionUi
import org.kimoteru.wallify.core.presentation.settings.PhotoColumnsUi
import org.kimoteru.wallify.core.presentation.settings.PhotoLayoutUi
import org.kimoteru.wallify.core.presentation.settings.ScreenLayoutUi
import org.kimoteru.wallify.core.presentation.settings.ThemeModeUi
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.nav_settings
import org.kimoteru.wallify.feature.settings.presentation.components.SettingsComponent
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsContract.UiEvent
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsContract.UiState
import org.kimoteru.wallify.feature.settings.presentation.ui.utils.SettingsList
import org.kimoteru.wallify.feature.settings.presentation.ui.utils.rememberSettingsMaxWidth

object SettingsContract {
    /** The account block: the name, the line under it (the email, or the handle without one) and the avatar. */
    @Immutable
    data class Account(
        val name: String,
        val subtitle: String,
        val avatar: AvatarUi
    )

    @Immutable
    data class UiState(
        /** The signed-in user, ready to draw; `null` while there is none. */
        val account: Account? = null,
        val themeModes: List<ThemeModeUi> = ThemeModeUi.entries,
        val themeMode: ThemeModeUi = ThemeModeUi.System,
        val graphicsModes: List<GraphicsModeUi> = GraphicsModeUi.entries,
        val graphicsMode: GraphicsModeUi = GraphicsModeUi.Auto,
        /** What the automatic choice is on this device. */
        val deviceGraphics: GraphicsModeUi = GraphicsModeUi.Full,
        /** The glasses the graphics allow; one is no choice, and the light graphics have none. */
        val glassModes: List<GlassModeUi> = GlassModeUi.entries,
        val glassMode: GlassModeUi? = GlassModeUi.Liquid,
        val glass: GlassSettings = GlassSettings(),
        /** The strengths the chosen glass has. */
        val glassParameters: List<GlassParameterUi> = GlassParameterUi.entries,
        /** At least one strength differs from the default. */
        val canResetGlass: Boolean = false,
        val animationSpeeds: List<AnimationSpeedUi> = AnimationSpeedUi.entries,
        val animationSpeed: AnimationSpeedUi = AnimationSpeedUi.Normal,
        val motions: List<MotionUi> = MotionUi.entries,
        val motion: MotionSettings = MotionSettings(),
        /** With the animations off there is nothing to choose between. */
        val isMotionAvailable: Boolean = true,
        val hapticStrengths: List<HapticStrengthUi> = HapticStrengthUi.entries,
        val hapticKinds: List<HapticKindUi> = HapticKindUi.entries,
        val haptics: HapticSettings = HapticSettings(),
        val photoLayouts: List<PhotoLayoutUi> = PhotoLayoutUi.entries,
        val photoLayout: PhotoLayoutUi = PhotoLayoutUi.Masonry,
        val columnOptions: List<PhotoColumnsUi> = PhotoColumnsUi.entries,
        val photoColumns: PhotoColumnsUi = PhotoColumnsUi.Auto,
        /** The list always has its own number of columns, so the choice is shown for the other layouts only. */
        val isPhotoColumnsAvailable: Boolean = true,
        val screenLayouts: List<ScreenLayoutUi> = ScreenLayoutUi.entries,
        val screenLayout: ScreenLayoutUi = ScreenLayoutUi.Auto,
        /** The original is only for downloads: on screen it is a huge file for no visible gain. */
        val viewImageQualities: List<ImageQualityUi> = ImageQualityUi.entries - ImageQualityUi.Original,
        val downloadImageQualities: List<ImageQualityUi> = ImageQualityUi.entries,
        val listImageQuality: ImageQualityUi = ImageQualityUi.Medium,
        val detailImageQuality: ImageQualityUi = ImageQualityUi.High,
        val downloadImageQuality: ImageQualityUi = ImageQualityUi.Original,
        val languages: List<AppLanguage> = SupportedLanguages,

        val languageTag: String = SupportedLanguages.first().tag,
        val requestTotal: Long = 0L,
        /** There is something to reset: at least one request is counted. */
        val canResetRequestStats: Boolean = false,
        /** The most requested endpoints, the first is requested most. */
        val topEndpoints: List<EndpointStat> = emptyList(),
        val rateLimit: RateLimit? = null,
        /** Requests per local day for the last days, the oldest first and today last; days without requests are 0. */
        val requestDays: List<Long> = emptyList(),
        val requestDaysTotal: Long = 0L,
        val requestDaysMax: Long = 0L
    ) : BaseContract.UiState

    sealed interface UiEvent : BaseContract.UiEvent {
        data class SelectTheme(val themeMode: ThemeModeUi) : UiEvent
        data class SelectGraphics(val graphicsMode: GraphicsModeUi) : UiEvent
        data class SelectGlass(val glassMode: GlassModeUi) : UiEvent
        data class ChangeGlass(val parameter: GlassParameterUi, val percent: Int) : UiEvent
        data object ResetGlass : UiEvent
        data class SelectAnimationSpeed(val animationSpeed: AnimationSpeedUi) : UiEvent
        data class ToggleMotion(val motion: MotionUi, val isOn: Boolean) : UiEvent
        data class SelectHapticStrength(val strength: HapticStrengthUi) : UiEvent
        data class ToggleHaptic(val kind: HapticKindUi, val isOn: Boolean) : UiEvent
        data class SelectPhotoLayout(val photoLayout: PhotoLayoutUi) : UiEvent

        /** `null` is the automatic number of columns. */
        data class SelectPhotoColumns(val columns: PhotoColumnsUi) : UiEvent

        data class SelectScreenLayout(val screenLayout: ScreenLayoutUi) : UiEvent

        data class SelectListImageQuality(val quality: ImageQualityUi) : UiEvent

        data class SelectDetailImageQuality(val quality: ImageQualityUi) : UiEvent

        data class SelectDownloadImageQuality(val quality: ImageQualityUi) : UiEvent

        data class SelectLanguage(val languageTag: String) : UiEvent

        data object OpenDownloads : UiEvent

        data object SignOut : UiEvent

        data object ResetRequestStats : UiEvent
    }
}

@Preview
@Composable
fun PreviewSettingsUi() {
    AppTheme {
        SettingsUi(
            modifier = Modifier.background(AppTheme.color.basic.background),
            component = object : SettingsComponent {
                @Composable
                override fun getUiState(): UiState = UiState()
            }
        )
    }
}

@Composable
fun SettingsUi(
    modifier: Modifier = Modifier,
    component: SettingsComponent
) {
    val appTypography = AppTheme.typography

    val uiState = component.getUiState()
    val obtainEvent = component::obtainUiEvent
    val screenPadding = rememberScreenPadding()
    val isShortWindow = rememberIsShortWindow()
    val listState = rememberLazyListState()

    FloatingBarScreen(
        modifier = modifier,
        scrolledPx = { listState.scrolledPx() },
        isBarPinned = false,
        bar = {
            // As wide as the columns and centered like them, so the title starts over the first card in any window.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = screenPadding.start,
                        top = screenPadding.underButtonsTop,
                        end = screenPadding.end
                    ),
                contentAlignment = Alignment.TopCenter
            ) {
                DefaultTopBar(
                    modifier = Modifier.widthIn(max = rememberSettingsMaxWidth()),
                    title = stringResource(Res.string.nav_settings),
                    titleStyle = if (isShortWindow) appTypography.h5.semiBold else appTypography.h2.bold,
                    paddingValues = PaddingValues()
                )
            }
        }
    ) { topPadding ->
        SettingsList(
            modifier = Modifier.fillMaxSize(),
            uiState = uiState,
            state = listState,
            contentPadding = PaddingValues(
                start = screenPadding.start,
                top = topPadding,
                end = screenPadding.end,
                bottom = screenPadding.bottom
            ),
            obtainEvent = obtainEvent
        )
    }
}