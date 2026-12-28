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
import org.kimoteru.wallify.core.domain.repository.AuthRepository
import org.kimoteru.wallify.core.domain.repository.ConnectivityRepository
import org.kimoteru.wallify.core.domain.repository.DownloadRepository
import org.kimoteru.wallify.core.domain.repository.DownloadResult
import org.kimoteru.wallify.core.domain.repository.UserRepository
import org.kimoteru.wallify.core.domain.repository.WallpaperRepository
import org.kimoteru.wallify.core.domain.repository.WallpaperResult
import org.kimoteru.wallify.core.domain.usecase.invoke
import org.kimoteru.wallify.core.domain.usecase.settings.ObserveUserSettingsUseCase
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.platform.managers.system.SystemFeatures
import org.kimoteru.wallify.core.presentation.base.BaseNavigationComponentCore
import org.kimoteru.wallify.core.presentation.base.BaseNavigationEvent
import org.kimoteru.wallify.core.presentation.base.BaseNavigationLogicCore
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.NotifierManager
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.model.NotifierDuration
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.model.NotifierModel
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
import org.kimoteru.wallify.feature.auth.presentation.components.AuthComponent
import org.kimoteru.wallify.feature.collections.presentation.components.CollectionComponent
import org.kimoteru.wallify.feature.downloads.presentation.components.DownloadsComponent
import org.kimoteru.wallify.feature.feed.presentation.components.FeedComponent
import org.kimoteru.wallify.feature.main.presentation.components.MainGraphComponent
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.Tab
import org.kimoteru.wallify.feature.photo.presentation.components.PhotoComponent
import org.kimoteru.wallify.feature.profile.presentation.components.ProfileComponent
import org.kimoteru.wallify.feature.root.presentation.ui.RootGraphContract.UiEvent
import org.kimoteru.wallify.feature.root.presentation.ui.RootGraphContract.UiState
import org.kimoteru.wallify.feature.splash.presentation.components.SplashComponent
import org.koin.core.annotation.Factory

interface RootGraphComponent : BaseNavigationComponentCore<UiState, UiEvent, RootGraphComponent.Child, Nothing> {
    sealed interface Child : BaseNavigationComponentCore.BaseNavigationChild {
        class Splash(val component: SplashComponent) : Child
        class Main(val component: MainGraphComponent) : Child
        class Search(val component: FeedComponent) : Child
        class Photo(val photoId: String, val component: PhotoComponent) : Child
        class Profile(val component: ProfileComponent) : Child
        class Collection(val component: CollectionComponent) : Child
        class Downloads(val component: DownloadsComponent) : Child
        class Auth(val component: AuthComponent) : Child
    }
}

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
    private val connectivityRepository: ConnectivityRepository,
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val downloadRepository: DownloadRepository,
    private val wallpaperRepository: WallpaperRepository,
    private val notifierManager: NotifierManager,
    systemFeatures: SystemFeatures,
    observeUserSettings: ObserveUserSettingsUseCase
) : BaseNavigationLogicCore<UiState, UiEvent, RootGraphNavigationEvent, Nothing>() {

    private val isSplashFinished = MutableStateFlow(false)

    private val notifierManagerLogic = getNotifierManagerLogic(coroutineScope)

    /** The snackbar on screen is the no-internet one, so coming back online may dismiss it. */
    private var isOfflineNotice = false

    override val uiState: StateFlow<UiState> = combineState(
        coroutineScope,
        notifierManagerLogic.uiState,
        observeUserSettings(),
        initialValue = UiState(
            hasSystemFrame = systemFeatures.hasSystemFrame,
            hasCommandKey = systemFeatures.hasCommandKey,
            hasSystemSplash = systemFeatures.hasSystemSplash,
            glassLook = UserSettings.Default.toGlassLook(systemFeatures.deviceTier),
            motion = UserSettings.Default.toAppMotion(systemFeatures.deviceTier)
        )
    ) { notifierManagerState, settings ->
        val tier = settings.drawnTier(systemFeatures.deviceTier)

        UiState(
            hasSystemFrame = systemFeatures.hasSystemFrame,
            hasCommandKey = systemFeatures.hasCommandKey,
            hasSystemSplash = systemFeatures.hasSystemSplash,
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

    override fun obtainUiEvent(event: UiEvent) {
        when (event) {
            is UiEvent.NotifierManagerEvent -> notifierManagerLogic.obtainUiEvent(event.event)
            is UiEvent.OpenTab -> navigate(RootGraphNavigationEvent.OpenTab(event.tab))
            is UiEvent.OpenDownloads -> navigate(RootGraphNavigationEvent.OpenDownloads)
            is UiEvent.LanguageApplied -> readStrings()
        }
    }

    override fun onCreate() {
        coroutineScope.launch {
            launch {
                notifierManager.snackbarRequests.collectLatest { model ->
                    // Offline already shows its own snackbar, so a failed action does not add a second one.
                    if (connectivityRepository.isOnline.value) notifierManagerLogic.show(model)
                }
            }

            launch {
                connectivityRepository.isOnline.collectLatest { isOnline ->
                    if (isOnline) {
                        if (isOfflineNotice) {
                            isOfflineNotice = false
                            notifierManagerLogic.dismiss()
                        }
                    } else {
                        isOfflineNotice = true
                        notifierManagerLogic.show(
                            NotifierModel(
                                message = getString(Res.string.error_no_internet),
                                duration = NotifierDuration.Indefinite
                            )
                        )
                    }
                }
            }

            launch {
                notifierManager.dismissRequests.collectLatest { model ->
                    notifierManagerLogic.dismiss(model)
                }
            }

            launch {
                userRepository.currentUserLoadError.collectLatest { error ->
                    if (error != null) showErrorWithRetry(error) { userRepository.retryCurrentUserLoad() }
                }
            }

            launch {
                downloadRepository.results.collect { result -> showDownloadResult(result) }
            }

            launch {
                wallpaperRepository.results.collect { result -> showWallpaperResult(result) }
            }

            launch {
                isSplashFinished.first { it }

                authRepository.isSignedIn.distinctUntilChanged().collectLatest { isSignedIn ->
                    navigate(if (isSignedIn) RootGraphNavigationEvent.Main else RootGraphNavigationEvent.Auth)
                }
            }
        }
    }

    /**
     * A string is read from the file on its first use, on the main thread: a sheet with twenty new ones opens with a
     * hitch. Read here in the background, they all come from the memory.
     */
    @OptIn(ExperimentalResourceApi::class)
    private fun readStrings() {
        coroutineScope.launch(dispatchers.io) {
            Res.allStringResources.values.forEach { resource -> getString(resource) }
        }
    }

    /** The user may be on any screen by the end of a download, so the root tells about it. */
    private suspend fun showDownloadResult(result: DownloadResult) {
        when (result) {
            is DownloadResult.Saved -> notifierManager.showWithAction(
                message = getString(Res.string.downloads_saved),
                actionLabel = getString(Res.string.downloads_show),
                imageUrl = result.download.previewUrl
            ) {
                showFile(result.download.id)
            }

            // The data layer ends the session on 401 itself, and the root shows the sign-in.
            is DownloadResult.Failed -> if (!result.error.isUnauthorized) {
                showErrorWithRetry(result.error) { downloadRepository.retry(result.download.id) }
            }
        }
    }

    /** The desktop is behind the window, so the change itself is not seen. */
    private suspend fun showWallpaperResult(result: WallpaperResult) {
        when (result) {
            is WallpaperResult.Changed -> notifierManager.showDone(
                message = getString(Res.string.photo_wallpaper_set),
                imageUrl = result.photo.urls.small
            )

            is WallpaperResult.Failed -> if (!result.error.isUnauthorized) {
                showErrorWithRetry(result.error) { wallpaperRepository.set(result.photo, result.placement) }
            }
        }
    }

    private fun showFile(id: String) {
        coroutineScope.launch {
            val answer = if (downloadRepository.canReveal) {
                downloadRepository.reveal(id)
            } else {
                downloadRepository.open(id)
            }
            answer.onError { notifierManager.showShort(getString(Res.string.downloads_file_gone)) }
        }
    }

    /** The splash is over (or the app was restored past it): from now on the session decides the screen. */
    fun onSplashFinished() {
        isSplashFinished.value = true
    }

    override fun onResume() = connectivityRepository.start()

    override fun onPause() = connectivityRepository.stop()
}

sealed interface RootGraphNavigationEvent : BaseNavigationEvent {
    data object Main : RootGraphNavigationEvent
    data object Auth : RootGraphNavigationEvent
    data class OpenTab(val tab: Tab) : RootGraphNavigationEvent
    data object OpenDownloads : RootGraphNavigationEvent
}