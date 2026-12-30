package org.kimoteru.wallify.feature.root.presentation.components

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.getString
import org.kimoteru.wallify.core.common.flow.combineState
import org.kimoteru.wallify.core.common.response.onError
import org.kimoteru.wallify.core.domain.repository.DownloadResult
import org.kimoteru.wallify.core.domain.repository.WallpaperResult
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.platform.managers.system.SystemFeatures
import org.kimoteru.wallify.core.presentation.base.BaseNavigationEvent
import org.kimoteru.wallify.core.presentation.base.BaseNavigationLogicCore
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.NotifierManager
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.model.NotifierDuration
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.model.NotifierModel
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.presentation.ui.NotifierManagerContract
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.presentation.ui.getNotifierManagerLogic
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
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.Tab
import org.kimoteru.wallify.feature.root.domain.RootGraphScreenRepository
import org.kimoteru.wallify.feature.root.presentation.ui.RootGraphContract.UiEvent
import org.kimoteru.wallify.feature.root.presentation.ui.RootGraphContract.UiState
import org.koin.core.annotation.Factory

/**
 * Root-level logic shared by every screen:
 * - hosts the snackbar: no internet while the device is offline, and a failed load of the signed-in user while it
 *   is online,
 * - tracks internet availability while the app is in the foreground,
 * - passes the color scheme, the screen layout and the photo layout chosen in the settings to the apps and
 *   screens,
 * - tells the desktop app what the system gives its window ([SystemFeatures]),
 * - guards the app: after the splash the user without a session sees the sign-in screen, the signed-in user sees
 *   the main screens, and the screen follows every later change of the session (sign-in, sign-out, expired token),
 * - tells how every download and every change of the wallpaper has ended, whatever screen is open,
 * - tells the user when the signed-in user's data could not be loaded, with a repeat. Offline needs no extra notice:
 *   the snackbar is already up, and the data is loaded again when the connection returns.
 *
 * An expired session needs nothing here: the data layer ends it on a rejected token, and the screen follows
 * `isSignedIn`.
 */
@Factory
class RootGraphLogic(
    private val repository: RootGraphScreenRepository,
    private val notifierManager: NotifierManager,
    private val systemFeatures: SystemFeatures
) : BaseNavigationLogicCore<UiState, UiEvent, RootGraphNavigationEvent, Nothing>() {

    /** Set once: until then the splash is on screen and the session opens nothing. */
    private val isSplashFinished = MutableStateFlow(false)

    /** The snackbar that the root screen draws over every screen. */
    private val notifierManagerLogic = getNotifierManagerLogic(coroutineScope)

    /** The snackbar on screen is the no-internet one, so coming back online may dismiss it. */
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
            launch { notifierManager.snackbarRequests.collectLatest { model -> showRequestedSnackbar(model) } }

            launch { repository.isOnline.collectLatest { isOnline -> updateOfflineNotice(isOnline) } }

            launch { notifierManager.dismissRequests.collectLatest { model -> notifierManagerLogic.dismiss(model) } }

            launch {
                repository.currentUserLoadError.collectLatest { error ->
                    if (error != null) showErrorWithRetry(error) { repository.retryCurrentUserLoad() }
                }
            }

            launch { repository.downloadResults.collect { result -> showDownloadResult(result) } }

            launch { repository.wallpaperResults.collect { result -> showWallpaperResult(result) } }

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
            is UiEvent.OpenTab -> navigate(RootGraphNavigationEvent.OpenTab(event.tab))
            is UiEvent.OpenDownloads -> navigate(RootGraphNavigationEvent.OpenDownloads)
            is UiEvent.LanguageApplied -> loadStrings()
        }
    }

    /** The splash is over (or the app was restored past it): from now on the session decides the screen. */
    fun onSplashFinished() {
        isSplashFinished.value = true
    }

    /**
     * The state until the settings are read: what the system gives is known at once, the frame of a window cannot be
     * changed after it is shown.
     */
    private fun getInitialState() = UiState(
        hasSystemFrame = systemFeatures.hasSystemFrame,
        hasCommandKey = systemFeatures.hasCommandKey,
        hasSystemSplash = systemFeatures.hasSystemSplash,
        glassLook = UserSettings.Default.toGlassLook(systemFeatures.deviceTier),
        motion = UserSettings.Default.toAppMotion(systemFeatures.deviceTier)
    )

    /** The state by the saved [settings]; a line per field of the state. */
    private fun toUiState(
        notifierManagerState: NotifierManagerContract.UiState,
        settings: UserSettings
    ): UiState {
        val tier = settings.drawnTier(systemFeatures.deviceTier)

        return getInitialState().copy(
            notifierManagerState = notifierManagerState,
            themeMode = settings.themeMode.toPresentation(),
            glassLook = settings.toGlassLook(tier),
            animationSpeed = settings.animationSpeed.toPresentation(),
            motion = settings.toAppMotion(tier),
            haptics = settings.haptics.toHapticLook(),
            photoLayout = settings.photoLayout.toPresentation(),
            photoColumns = settings.photoColumns,
            screenLayout = settings.screenLayout.toPresentation(),
            languageTag = settings.languageTag,
            isSettingsLoaded = true
        )
    }

    /** Shows the snackbar a screen asked for. Offline has its own one, so a failed action adds no second one. */
    private fun showRequestedSnackbar(model: NotifierModel) {
        if (repository.isOnline.value) notifierManagerLogic.show(model)
    }

    /** Holds the no-internet snackbar while the device is offline. */
    private suspend fun updateOfflineNotice(isOnline: Boolean) {
        if (isOnline) hideOfflineNotice() else showOfflineNotice()
    }

    /** Dismisses the no-internet snackbar, and no other one. */
    private fun hideOfflineNotice() {
        if (isVisibleOfflineNotice) {
            isVisibleOfflineNotice = false
            notifierManagerLogic.dismiss()
        }
    }

    /** The no-internet snackbar stays until the connection returns. */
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

    /** The snackbar of a saved photo leads to its file. */
    private suspend fun showSavedDownload(result: DownloadResult.Saved) {
        notifierManager.showWithAction(
            message = getString(Res.string.downloads_saved),
            actionLabel = getString(Res.string.downloads_show),
            imageUrl = result.download.previewUrl
        ) {
            showDownloadedFile(result.download.id)
        }
    }

    /** Offers a repeat. The data layer ends the session on 401 itself, and the root shows the sign-in. */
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

    /** Offers to set the wallpaper again the same way; a rejected session is handled by the data layer. */
    private suspend fun showFailedWallpaper(result: WallpaperResult.Failed) {
        if (!result.error.isUnauthorized) {
            showErrorWithRetry(result.error) { repository.setWallpaper(result.photo, result.placement) }
        }
    }

    /** Shows the saved file of the download [id], or tells that it is gone. */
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
    @OptIn(ExperimentalResourceApi::class)
    private fun loadStrings() {
        coroutineScope.launch(dispatchers.io) {
            Res.allStringResources.values.forEach { resource -> getString(resource) }
        }
    }
}

/** Where the root graph goes when its logic says so. */
sealed interface RootGraphNavigationEvent : BaseNavigationEvent {

    /** The screens of the signed-in user. */
    data object Main : RootGraphNavigationEvent

    /** The sign-in. */
    data object Auth : RootGraphNavigationEvent

    /** The tabs with [tab] chosen, from any screen over them. */
    data class OpenTab(val tab: Tab) : RootGraphNavigationEvent

    /** The list of the downloads. */
    data object OpenDownloads : RootGraphNavigationEvent
}