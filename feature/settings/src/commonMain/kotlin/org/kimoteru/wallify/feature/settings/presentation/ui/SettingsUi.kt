package org.kimoteru.wallify.feature.settings.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.FloatingBarScreen
import org.kimoteru.wallify.core.designsystem.ui.glass.rememberScreenPadding
import org.kimoteru.wallify.core.designsystem.ui.glass.scrolledPx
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
import org.kimoteru.wallify.feature.settings.presentation.components.SettingsComponent
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsContract.UiEvent
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsContract.UiState
import org.kimoteru.wallify.feature.settings.presentation.ui.utils.SettingsList
import org.kimoteru.wallify.feature.settings.presentation.ui.utils.SettingsTitleBar

/** The state and the events of the settings screen. */
object SettingsContract {
    /** The account block: the name, the line under it (the email, or the handle without one) and the avatar. */
    @Immutable
    data class Account(
        val name: String,
        val subtitle: String,
        val avatar: AvatarUi
    )

    /** What the settings screen draws: every choice with its options, the account and the request numbers. */
    @Immutable
    data class UiState(
        /** The signed-in user, ready to draw; `null` while there is none. */
        val account: Account? = null,
        /** The color schemes to choose from. */
        val themeModes: List<ThemeModeUi> = ThemeModeUi.entries,
        /** The chosen color scheme. */
        val themeMode: ThemeModeUi = ThemeModeUi.System,
        /** The levels of graphics to choose from. */
        val graphicsModes: List<GraphicsModeUi> = GraphicsModeUi.entries,
        /** The chosen level of graphics. */
        val graphicsMode: GraphicsModeUi = GraphicsModeUi.Auto,
        /** What the automatic choice is on this device. */
        val deviceGraphics: GraphicsModeUi = GraphicsModeUi.Full,
        /** The glasses the graphics allow; one is no choice, and the light graphics have none. */
        val glassModes: List<GlassModeUi> = GlassModeUi.entries,
        /** The glass that is drawn; `null` when the graphics draw none. */
        val glassMode: GlassModeUi? = GlassModeUi.Liquid,
        /** The chosen strengths of the glass. */
        val glass: GlassSettings = GlassSettings(),
        /** The strengths the chosen glass has. */
        val glassParameters: List<GlassParameterUi> = GlassParameterUi.entries,
        /** At least one strength differs from the default. */
        val canResetGlass: Boolean = false,
        /** The speeds of animations to choose from. */
        val animationSpeeds: List<AnimationSpeedUi> = AnimationSpeedUi.entries,
        /** The chosen speed of animations. */
        val animationSpeed: AnimationSpeedUi = AnimationSpeedUi.Normal,
        /** The kinds of motion the graphics can draw. */
        val motions: List<MotionUi> = MotionUi.entries,
        /** Which kinds of motion are on. */
        val motion: MotionSettings = MotionSettings(),
        /** With the animations off there is nothing to choose between. */
        val isMotionAvailable: Boolean = true,
        /** The strengths of vibration to choose from. */
        val hapticStrengths: List<HapticStrengthUi> = HapticStrengthUi.entries,
        /** The kinds of actions that can vibrate. */
        val hapticKinds: List<HapticKindUi> = HapticKindUi.entries,
        /** The chosen vibration: its strength and kinds. */
        val haptics: HapticSettings = HapticSettings(),
        /** The layouts of the photo lists to choose from. */
        val photoLayouts: List<PhotoLayoutUi> = PhotoLayoutUi.entries,
        /** The chosen layout of the photo lists. */
        val photoLayout: PhotoLayoutUi = PhotoLayoutUi.Masonry,
        /** The numbers of columns to choose from. */
        val columnOptions: List<PhotoColumnsUi> = PhotoColumnsUi.entries,
        /** The chosen number of columns. */
        val photoColumns: PhotoColumnsUi = PhotoColumnsUi.Auto,
        /** The list always has its own number of columns, so the choice is shown for the other layouts only. */
        val isPhotoColumnsAvailable: Boolean = true,
        /** The screen layouts to choose from. */
        val screenLayouts: List<ScreenLayoutUi> = ScreenLayoutUi.entries,
        /** The chosen screen layout. */
        val screenLayout: ScreenLayoutUi = ScreenLayoutUi.Auto,
        /** The original is only for downloads: on screen it is a huge file for no visible gain. */
        val viewImageQualities: List<ImageQualityUi> = ImageQualityUi.entries - ImageQualityUi.Original,
        /** The qualities a file can be downloaded in. */
        val downloadImageQualities: List<ImageQualityUi> = ImageQualityUi.entries,
        /** The chosen quality of the pictures in lists. */
        val listImageQuality: ImageQualityUi = ImageQualityUi.Medium,
        /** The chosen quality of the picture on the photo screen. */
        val detailImageQuality: ImageQualityUi = ImageQualityUi.High,
        /** The chosen quality of the downloaded files. */
        val downloadImageQuality: ImageQualityUi = ImageQualityUi.Original,
        /** The languages the app is translated into. */
        val languages: List<AppLanguage> = SupportedLanguages,
        /** The tag of the chosen language. */
        val languageTag: String = SupportedLanguages.first().tag,
        /** How many requests have been counted. */
        val requestTotal: Long = 0L,
        /** There is something to reset: at least one request is counted. */
        val canResetRequestStats: Boolean = false,
        /** The most requested endpoints, the first is requested most. */
        val topEndpoints: List<EndpointStat> = emptyList(),
        /** What is left of the limit of the backend; `null` until it is known. */
        val rateLimit: RateLimit? = null,
        /** Requests per local day for the last days, the oldest first and today last; days without requests are 0. */
        val requestDays: List<Long> = emptyList(),
        /** The sum of [requestDays]. */
        val requestDaysTotal: Long = 0L,
        /** The busiest of [requestDays], the height of the chart. */
        val requestDaysMax: Long = 0L
    ) : BaseContract.UiState

    /** What the user does on the settings screen. */
    sealed interface UiEvent : BaseContract.UiEvent {
        /** Chooses the color scheme. */
        data class SelectTheme(val themeMode: ThemeModeUi) : UiEvent

        /** Chooses how heavy the drawing is. */
        data class SelectGraphics(val graphicsMode: GraphicsModeUi) : UiEvent

        /** Chooses the kind of the glass. */
        data class SelectGlass(val glassMode: GlassModeUi) : UiEvent

        /** Sets one strength of the glass. */
        data class ChangeGlass(val parameter: GlassParameterUi, val percent: Int) : UiEvent

        /** Returns the strengths of the glass to the defaults. */
        data object ResetGlass : UiEvent

        /** Chooses how fast the animations are. */
        data class SelectAnimationSpeed(val animationSpeed: AnimationSpeedUi) : UiEvent

        /** Turns one kind of motion on or off. */
        data class ToggleMotion(val motion: MotionUi, val isOn: Boolean) : UiEvent

        /** Chooses how strong the vibration is. */
        data class SelectHapticStrength(val strength: HapticStrengthUi) : UiEvent

        /** Turns the vibration for one kind of action on or off. */
        data class ToggleHaptic(val kind: HapticKindUi, val isOn: Boolean) : UiEvent

        /** Chooses the layout of the photo lists. */
        data class SelectPhotoLayout(val photoLayout: PhotoLayoutUi) : UiEvent

        /** Chooses the number of columns of the photo lists. */
        data class SelectPhotoColumns(val columns: PhotoColumnsUi) : UiEvent

        /** Chooses the layout of the screens on a large window. */
        data class SelectScreenLayout(val screenLayout: ScreenLayoutUi) : UiEvent

        /** Chooses the quality of the pictures in lists. */
        data class SelectListImageQuality(val quality: ImageQualityUi) : UiEvent

        /** Chooses the quality of the picture on the photo screen. */
        data class SelectDetailImageQuality(val quality: ImageQualityUi) : UiEvent

        /** Chooses the quality of the downloaded files. */
        data class SelectDownloadImageQuality(val quality: ImageQualityUi) : UiEvent

        /** Chooses the language of the app. */
        data class SelectLanguage(val languageTag: String) : UiEvent

        /** Opens the list of the downloads. */
        data object OpenDownloads : UiEvent

        /** Ends the session. */
        data object SignOut : UiEvent

        /** Starts the count of the requests anew. */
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

/** The settings screen: the account, the look and behavior of the app and the numbers of its requests. */
@Composable
fun SettingsUi(
    modifier: Modifier = Modifier,
    component: SettingsComponent
) {
    val uiState = component.getUiState()
    val obtainEvent = component::obtainUiEvent
    val screenPadding = rememberScreenPadding()
    val listState = rememberLazyListState()

    FloatingBarScreen(
        modifier = modifier,
        scrolledPx = { listState.scrolledPx() },
        isBarPinned = false,
        bar = { SettingsTitleBar(screenPadding = screenPadding) }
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