package org.kimoteru.wallify.feature.settings.presentation.components

import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.kimoteru.wallify.core.common.flow.combineState
import org.kimoteru.wallify.core.model.settings.GlassSettings
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.model.user.User
import org.kimoteru.wallify.core.platform.managers.system.DeviceTier
import org.kimoteru.wallify.core.platform.managers.system.SystemFeatures
import org.kimoteru.wallify.core.presentation.base.BaseComponent
import org.kimoteru.wallify.core.presentation.base.BaseLogic
import org.kimoteru.wallify.core.presentation.base.BaseNavigationEvent
import org.kimoteru.wallify.core.presentation.photo.handle
import org.kimoteru.wallify.core.presentation.photo.toAvatarUi
import org.kimoteru.wallify.core.presentation.settings.AnimationModeUi
import org.kimoteru.wallify.core.presentation.settings.GlassModeUi
import org.kimoteru.wallify.core.presentation.settings.GlassParameterUi
import org.kimoteru.wallify.core.presentation.settings.PhotoLayoutUi
import org.kimoteru.wallify.core.presentation.settings.animationModeOn
import org.kimoteru.wallify.core.presentation.settings.drawnTier
import org.kimoteru.wallify.core.presentation.settings.glassModeOn
import org.kimoteru.wallify.core.presentation.settings.motionsOn
import org.kimoteru.wallify.core.presentation.settings.toDomain
import org.kimoteru.wallify.core.presentation.settings.toGraphicsMode
import org.kimoteru.wallify.core.presentation.settings.toPhotoColumns
import org.kimoteru.wallify.core.presentation.settings.toPresentation
import org.kimoteru.wallify.feature.settings.domain.SettingsScreenRepository
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsContract.Account
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsContract.UiEvent
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsContract.UiState
import org.koin.core.annotation.Factory

interface SettingsComponent : BaseComponent<UiState, UiEvent>

/**
 * A choice is only saved and the root graph applies it; signing out needs no navigation here: the root graph sees the
 * missing session.
 */
@Factory
class SettingsLogic(
    private val repository: SettingsScreenRepository,
    systemFeatures: SystemFeatures
) : BaseLogic<UiState, UiEvent, SettingsNavigationEvent>() {

    /** Read from the start so that the first state is drawn by them. */
    private val settings: StateFlow<UserSettings> = repository.settings
        .stateIn(coroutineScope, SharingStarted.Eagerly, UserSettings.Default)

    // A mapper with a line per field, so it is longer than the limit of a function.
    override val uiState: StateFlow<UiState> = combineState(
        coroutineScope,
        repository.currentUser,
        settings,
        repository.requestStats,
        initialValue = UiState(account = repository.currentUser.value?.toAccount())
    ) { user, userSettings, requestStats ->
        val requestDays = repository.getRequestDays(requestStats, REQUEST_DAYS).map { it.count }
        val photoLayout = userSettings.photoLayout.toPresentation()
        val tier = userSettings.drawnTier(systemFeatures.deviceTier)
        val glassMode = userSettings.glassModeOn(tier)
        val animationMode = userSettings.animationModeOn(systemFeatures)

        UiState(
            account = user?.toAccount(),
            themeMode = userSettings.themeMode.toPresentation(),
            graphicsMode = userSettings.graphicsMode.toPresentation(),
            deviceGraphics = systemFeatures.deviceTier.toGraphicsMode(),
            glassModes = if (tier == DeviceTier.High) GlassModeUi.entries else listOfNotNull(glassMode),
            glassMode = glassMode,
            glass = userSettings.glass,
            glassParameters = GlassParameterUi.entries.filter { glassMode in it.modes },
            canResetGlass = userSettings.glass != GlassSettings(),
            animationMode = animationMode,
            motions = motionsOn(tier),
            motion = userSettings.motion,
            haptics = userSettings.haptics,
            isMotionAvailable = animationMode != AnimationModeUi.Off,
            photoLayout = photoLayout,
            photoColumns = userSettings.photoColumns.toPhotoColumns(),
            isPhotoColumnsAvailable = photoLayout != PhotoLayoutUi.List,
            screenLayout = userSettings.screenLayout.toPresentation(),
            listImageQuality = userSettings.listImageQuality.toPresentation(),
            detailImageQuality = userSettings.detailImageQuality.toPresentation(),
            downloadImageQuality = userSettings.downloadImageQuality.toPresentation(),
            languageTag = userSettings.languageTag,
            requestTotal = requestStats.total,
            canResetRequestStats = requestStats.total > 0L,
            topEndpoints = requestStats.endpoints.take(TOP_ENDPOINTS),
            rateLimit = requestStats.rateLimit,
            requestDays = requestDays,
            requestDaysTotal = requestDays.sum(),
            requestDaysMax = requestDays.maxOrNull() ?: 0L
        )
    }

    override fun obtainUiEvent(event: UiEvent) {
        when (event) {
            is UiEvent.SelectTheme -> saveSettings { copy(themeMode = event.themeMode.toDomain()) }
            is UiEvent.SelectGraphics -> saveSettings { copy(graphicsMode = event.graphicsMode.toDomain()) }
            is UiEvent.SelectGlass -> saveSettings { copy(glassMode = event.glassMode.toDomain()) }
            is UiEvent.ChangeGlass -> saveSettings { copy(glass = event.parameter.change(glass, event.percent)) }
            is UiEvent.ResetGlass -> saveSettings { copy(glass = GlassSettings()) }
            is UiEvent.SelectAnimationMode -> saveSettings { copy(animationMode = event.animationMode.toDomain()) }
            is UiEvent.ToggleMotion -> saveSettings { copy(motion = event.motion.change(motion, event.isOn)) }
            is UiEvent.SelectHapticStrength -> saveSettings {
                copy(haptics = haptics.copy(strength = event.strength.toDomain()))
            }
            is UiEvent.ToggleHaptic -> saveSettings { copy(haptics = event.kind.change(haptics, event.isOn)) }
            is UiEvent.SelectPhotoLayout -> saveSettings { copy(photoLayout = event.photoLayout.toDomain()) }
            is UiEvent.SelectPhotoColumns -> saveSettings { copy(photoColumns = event.columns.toDomain()) }
            is UiEvent.SelectScreenLayout -> saveSettings { copy(screenLayout = event.screenLayout.toDomain()) }
            is UiEvent.SelectListImageQuality -> saveSettings { copy(listImageQuality = event.quality.toDomain()) }
            is UiEvent.SelectDetailImageQuality -> saveSettings { copy(detailImageQuality = event.quality.toDomain()) }
            is UiEvent.SelectDownloadImageQuality -> saveSettings {
                copy(downloadImageQuality = event.quality.toDomain())
            }
            is UiEvent.SelectLanguage -> saveSettings { copy(languageTag = event.languageTag) }
            is UiEvent.OpenDownloads -> navigate(SettingsNavigationEvent.OpenDownloads)
            is UiEvent.SignOut -> signOut()
            is UiEvent.ResetRequestStats -> resetRequestStats()
        }
    }

    private fun saveSettings(change: UserSettings.() -> UserSettings) {
        coroutineScope.launch {
            handleResponseDefault(request = { repository.updateSettings(change) })
        }
    }

    private fun signOut() {
        coroutineScope.launch {
            repository.signOut()
        }
    }

    private fun resetRequestStats() {
        coroutineScope.launch {
            handleResponseDefault(request = { repository.resetRequestStats() })
        }
    }

    private fun User.toAccount(): Account = Account(
        name = name,
        subtitle = email ?: handle(),
        avatar = toAvatarUi(imageUrl = profileImage?.medium)
    )

    private companion object {
        const val TOP_ENDPOINTS = 8

        const val REQUEST_DAYS = 30
    }
}

sealed interface SettingsNavigationEvent : BaseNavigationEvent {
    data object OpenDownloads : SettingsNavigationEvent
}