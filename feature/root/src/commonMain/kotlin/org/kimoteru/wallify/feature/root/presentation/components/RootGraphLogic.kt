package org.kimoteru.wallify.feature.root.presentation.components

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import org.kimoteru.wallify.core.common.flow.combineState
import org.kimoteru.wallify.core.common.flow.mapDistinctBy
import org.kimoteru.wallify.core.common.response.onError
import org.kimoteru.wallify.core.domain.repository.DownloadResult
import org.kimoteru.wallify.core.domain.repository.WallpaperResult
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.platform.locale.setAppLocale
import org.kimoteru.wallify.core.platform.managers.system.SystemFeatures
import org.kimoteru.wallify.core.presentation.base.BaseNavigationEvent
import org.kimoteru.wallify.core.presentation.base.BaseNavigationLogicCore
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.NotifierManager
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.model.NotifierDuration
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.model.NotifierModel
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.presentation.ui.NotifierManagerContract
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.presentation.ui.getNotifierManagerLogic
import org.kimoteru.wallify.core.presentation.settings.animationModeOn
import org.kimoteru.wallify.core.presentation.settings.drawnTier
import org.kimoteru.wallify.core.presentation.settings.toAppMotion
import org.kimoteru.wallify.core.presentation.settings.toGlassLook
import org.kimoteru.wallify.core.presentation.settings.toHapticLook
import org.kimoteru.wallify.core.presentation.settings.toPresentation
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.allStringResources
import org.kimoteru.wallify.core.resources.generated.resources.downloads_file_gone
import org.kimoteru.wallify.core.resources.generated.resources.downloads_saved
import org.kimoteru.wallify.core.resources.generated.resources.downloads_show
import org.kimoteru.wallify.core.resources.generated.resources.error_no_internet
import org.kimoteru.wallify.core.resources.generated.resources.photo_wallpaper_set
import org.kimoteru.wallify.feature.root.domain.RootGraphScreenRepository
import org.kimoteru.wallify.feature.root.presentation.ui.RootGraphContract.UiEvent
import org.kimoteru.wallify.feature.root.presentation.ui.RootGraphContract.UiState
import org.koin.core.annotation.Factory

/** An expired session needs nothing here: the data layer ends it on a rejected token, and `isSignedIn` follows. */
@Factory
class RootGraphLogic(
    private val repository: RootGraphScreenRepository,
    private val notifierManager: NotifierManager,
    private val systemFeatures: SystemFeatures
) : BaseNavigationLogicCore<UiState, UiEvent, RootGraphNavigationEvent, Nothing>() {

    private val isSplashFinished = MutableStateFlow(false)

    private val notifierManagerLogic = getNotifierManagerLogic(coroutineScope)

    private var isVisibleOfflineNotice = false

    override val uiState: StateFlow<UiState> = combineState(
        coroutineScope,
        notifierManagerLogic.uiState,
        repository.userSettings,
        initialValue = getInitialState(),
        mapper = ::toUiState
    )

    override fun onCreate() {
        coroutineScope.launch {
            launch {
                notifierManager.snackbarRequests.collectLatest { model ->
                    showRequestedSnackbar(model)
                }
            }

            launch {
                repository.isOnline.collectLatest { isOnline ->
                    updateOfflineNotice(isOnline)
                }
            }

            launch {
                notifierManager.dismissRequests.collectLatest { model ->
                    notifierManagerLogic.dismiss(model)
                }
            }

            launch {
                repository.currentUserLoadError.collectLatest { error ->
                    if (error != null) {
                        showErrorWithRetry(error) {
                            repository.retryCurrentUserLoad()
                        }
                    }
                }
            }

            launch {
                repository.downloadResults.collect { result ->
                    showDownloadResult(result)
                }
            }

            launch {
                repository.wallpaperResults.collect { result ->
                    showWallpaperResult(result)
                }
            }

            launch {
                repository.userSettings
                    .mapDistinctBy { settings -> settings.languageTag }
                    .collectLatest { languageTag ->
                        // Before the strings: they are read in this locale, and the theme sets it only while drawing.
                        setAppLocale(languageTag)
                        loadStrings()
                    }
            }

            launch {
                isSplashFinished.first { it }

                repository.isSignedIn.distinctUntilChanged().collectLatest { isSignedIn ->
                    navigate(if (isSignedIn) RootGraphNavigationEvent.Main else RootGraphNavigationEvent.Auth)
                }
            }
        }
    }

    override fun onResume() = repository.startWatchingNetwork()

    override fun onPause() = repository.stopWatchingNetwork()

    override fun obtainUiEvent(event: UiEvent) {
        when (event) {
            is UiEvent.NotifierManagerEvent -> notifierManagerLogic.obtainUiEvent(event.event)
        }
    }

    fun onSplashFinished() {
        isSplashFinished.value = true
    }

    /** What the system gives is known before the settings are read: a window frame cannot change after it is shown. */
    private fun getInitialState() = UiState(
        hasSystemFrame = systemFeatures.hasSystemFrame,
        hasCommandKey = systemFeatures.hasCommandKey,
        glassLook = UserSettings.Default.toGlassLook(systemFeatures.deviceTier),
        animationMode = UserSettings.Default.animationModeOn(systemFeatures),
        motion = UserSettings.Default.toAppMotion(systemFeatures)
    )

    private fun toUiState(
        notifierManagerState: NotifierManagerContract.UiState,
        settings: UserSettings
    ): UiState {
        val tier = settings.drawnTier(systemFeatures.deviceTier)

        return getInitialState().copy(
            notifierManagerState = notifierManagerState,
            themeMode = settings.themeMode.toPresentation(),
            glassLook = settings.toGlassLook(tier),
            animationMode = settings.animationModeOn(systemFeatures),
            motion = settings.toAppMotion(systemFeatures),
            haptics = settings.haptics.toHapticLook(),
            photoLayout = settings.photoLayout.toPresentation(),
            photoColumns = settings.photoColumns,
            screenLayout = settings.screenLayout.toPresentation(),
            languageTag = settings.languageTag,
            isSettingsLoaded = true
        )
    }

    /** Offline has its own snackbar, so a failed action adds no second one. */
    private fun showRequestedSnackbar(model: NotifierModel) {
        if (repository.isOnline.value) notifierManagerLogic.show(model)
    }

    private suspend fun updateOfflineNotice(isOnline: Boolean) {
        if (isOnline) hideOfflineNotice() else showOfflineNotice()
    }

    private fun hideOfflineNotice() {
        if (isVisibleOfflineNotice) {
            isVisibleOfflineNotice = false
            notifierManagerLogic.dismiss()
        }
    }

    private suspend fun showOfflineNotice() {
        isVisibleOfflineNotice = true
        notifierManagerLogic.show(
            NotifierModel(
                message = getString(Res.string.error_no_internet),
                duration = NotifierDuration.Indefinite
            )
        )
    }

    /** The user may be on any screen by the end of a download, so the root tells about it. */
    private suspend fun showDownloadResult(result: DownloadResult) {
        when (result) {
            is DownloadResult.Saved -> showSavedDownload(result)
            is DownloadResult.Failed -> showFailedDownload(result)
        }
    }

    private suspend fun showSavedDownload(result: DownloadResult.Saved) {
        notifierManager.showWithAction(
            message = getString(Res.string.downloads_saved),
            actionLabel = getString(Res.string.downloads_show),
            imageUrl = result.download.previewUrl
        ) {
            showDownloadedFile(result.download.id)
        }
    }

    /** The data layer ends the session on 401 itself, and the root shows the sign-in. */
    private suspend fun showFailedDownload(result: DownloadResult.Failed) {
        if (!result.error.isUnauthorized) {
            showErrorWithRetry(result.error) { repository.retryDownload(result.download.id) }
        }
    }

    /** The desktop is behind the window, so the change itself is not seen. */
    private suspend fun showWallpaperResult(result: WallpaperResult) {
        when (result) {
            is WallpaperResult.Changed -> notifierManager.showDone(
                message = getString(Res.string.photo_wallpaper_set),
                imageUrl = result.photo.urls.small
            )

            is WallpaperResult.Failed -> showFailedWallpaper(result)
        }
    }

    /** A rejected session is handled by the data layer. */
    private suspend fun showFailedWallpaper(result: WallpaperResult.Failed) {
        if (!result.error.isUnauthorized) {
            showErrorWithRetry(result.error) { repository.setWallpaper(result.photo, result.placement) }
        }
    }

    private fun showDownloadedFile(id: String) {
        coroutineScope.launch {
            repository.showDownload(id)
                .onError { notifierManager.showShort(getString(Res.string.downloads_file_gone)) }
        }
    }

    /**
     * A string is read from the file on its first use, on the main thread: a sheet with twenty new ones opens with a
     * hitch. Read here in the background, they all come from the memory.
     */
    private suspend fun loadStrings() {
        withContext(dispatchers.io) {
            Res.allStringResources.values.forEach { resource -> getString(resource) }
        }
    }
}

sealed interface RootGraphNavigationEvent : BaseNavigationEvent {
    data object Main : RootGraphNavigationEvent
    data object Auth : RootGraphNavigationEvent
}