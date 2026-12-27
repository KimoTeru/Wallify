package org.kimoteru.wallify.feature.root.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.backhandler.BackDispatcher
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassMaterial
import org.kimoteru.wallify.core.domain.repository.AuthRepository
import org.kimoteru.wallify.core.domain.repository.CollectionRepository
import org.kimoteru.wallify.core.domain.repository.ConnectivityRepository
import org.kimoteru.wallify.core.domain.repository.DownloadRepository
import org.kimoteru.wallify.core.domain.repository.PhotoRepository
import org.kimoteru.wallify.core.domain.repository.RequestStatsRepository
import org.kimoteru.wallify.core.domain.repository.SearchRepository
import org.kimoteru.wallify.core.domain.repository.TopicRepository
import org.kimoteru.wallify.core.domain.repository.UserRepository
import org.kimoteru.wallify.core.domain.repository.UserSettingsRepository
import org.kimoteru.wallify.core.domain.repository.WallpaperRepository
import org.kimoteru.wallify.core.domain.usecase.settings.ObserveUserSettingsUseCase
import org.kimoteru.wallify.core.domain.usecase.settings.UpdateUserSettingsUseCase
import org.kimoteru.wallify.core.platform.managers.clipboard.ClipboardManager
import org.kimoteru.wallify.core.platform.managers.intent.IntentNavigator
import org.kimoteru.wallify.core.platform.managers.share.ShareManager
import org.kimoteru.wallify.core.platform.managers.system.DeviceTier
import org.kimoteru.wallify.core.platform.managers.system.SystemFeatures
import org.kimoteru.wallify.core.platform.time.DeviceClock
import org.kimoteru.wallify.core.presentation.commands.AppCommands
import org.kimoteru.wallify.core.presentation.commands.LocalAppCommands
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.data.NotifierManagerImpl
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.NotifierManager
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.presentation.ui.NotifierManagerLogic
import org.kimoteru.wallify.core.testing.data.SampleData
import org.kimoteru.wallify.core.testing.fake.FakeAppDispatchers
import org.kimoteru.wallify.core.testing.fake.FakeAuthRepository
import org.kimoteru.wallify.core.testing.fake.FakeClipboardManager
import org.kimoteru.wallify.core.testing.fake.FakeClockFormat
import org.kimoteru.wallify.core.testing.fake.FakeCollectionRepository
import org.kimoteru.wallify.core.testing.fake.FakeConnectivityRepository
import org.kimoteru.wallify.core.testing.fake.FakeDownloadRepository
import org.kimoteru.wallify.core.testing.fake.FakeIntentNavigator
import org.kimoteru.wallify.core.testing.fake.FakePhotoRepository
import org.kimoteru.wallify.core.testing.fake.FakeRequestStatsRepository
import org.kimoteru.wallify.core.testing.fake.FakeSearchRepository
import org.kimoteru.wallify.core.testing.fake.FakeShareManager
import org.kimoteru.wallify.core.testing.fake.FakeSystemFeatures
import org.kimoteru.wallify.core.testing.fake.FakeTimeProvider
import org.kimoteru.wallify.core.testing.fake.FakeTimeZoneProvider
import org.kimoteru.wallify.core.testing.fake.FakeTopicRepository
import org.kimoteru.wallify.core.testing.fake.FakeUserRepository
import org.kimoteru.wallify.core.testing.fake.FakeUserSettingsRepository
import org.kimoteru.wallify.core.testing.fake.FakeWallpaperRepository
import org.kimoteru.wallify.feature.auth.presentation.components.AuthLogic
import org.kimoteru.wallify.feature.collections.presentation.components.CollectionLogic
import org.kimoteru.wallify.feature.collections.presentation.components.CollectionsLogic
import org.kimoteru.wallify.feature.downloads.presentation.components.DownloadsLogic
import org.kimoteru.wallify.feature.feed.presentation.components.FeedLogic
import org.kimoteru.wallify.feature.main.presentation.components.MainGraphLogic
import org.kimoteru.wallify.feature.photo.presentation.components.PhotoLogic
import org.kimoteru.wallify.feature.profile.presentation.components.ProfileLogic
import org.kimoteru.wallify.feature.profile.presentation.components.ProfileTarget
import org.kimoteru.wallify.feature.random.presentation.components.RandomLogic
import org.kimoteru.wallify.feature.root.presentation.components.DefaultRootGraphComponent
import org.kimoteru.wallify.feature.root.presentation.components.RootGraphLogic
import org.kimoteru.wallify.feature.root.presentation.ui.RootGraphUi
import org.kimoteru.wallify.feature.settings.presentation.components.SettingsLogic
import org.kimoteru.wallify.feature.splash.presentation.components.SplashLogic
import org.kimoteru.wallify.feature.topics.presentation.components.TopicsLogic
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

/** The first test of a process also loads Compose: on a busy computer that takes more than five seconds. */
internal const val TIMEOUT_MILLIS = 20_000L

/** The first card of the feed: a photo is named by its author. */
internal const val FEED_PHOTO = "Jane Example"

private const val SETTLE_ROUNDS = 3

/** The whole app in memory: the real screens, logics and navigation over the photo service of [SampleData]. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
abstract class AppTest {

    internal val queue = StandardTestDispatcher()
    internal val authRepository = FakeAuthRepository().apply { session.tryEmit(true) }
    internal val connectivityRepository = FakeConnectivityRepository()
    internal val settingsRepository = FakeUserSettingsRepository()
    internal val wallpaperRepository = FakeWallpaperRepository()
    internal val downloadRepository = FakeDownloadRepository()
    internal val shareManager = FakeShareManager()
    internal val intentNavigator = FakeIntentNavigator()
    internal val commands = AppCommands(modifierName = "⌘", shiftName = "⇧")
    internal var feedPhotos = SampleData.photos
    internal var allCollections = SampleData.collections
    private val back = BackDispatcher()

    @BeforeTest
    fun startKoinWithFakes() {
        startKoin { modules(repositories, logics) }
    }

    @AfterTest
    fun stopKoinAfterTest() = stopKoin()

    internal fun appTest(
        window: TestWindow = TestWindow.Phone,
        height: Float = window.height,
        glass: GlassMaterial = GlassMaterial.Plain,
        overlay: @Composable () -> Unit = {},
        block: SkikoComposeUiTest.() -> Unit
    ) {
        val lifecycle = LifecycleRegistry()
        val root = DefaultRootGraphComponent(
            componentContext = DefaultComponentContext(lifecycle = lifecycle, backHandler = back),
            finishApp = {}
        )
        lifecycle.resume()

        screenTest(
            window = window,
            height = height,
            glass = glass,
            screen = {
                CompositionLocalProvider(LocalAppCommands provides commands) {
                    RootGraphUi(component = root)
                    overlay()
                }
            },
            block = block
        )
    }

    internal fun SkikoComposeUiTest.waitForControl(name: String) {
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) {
            queue.scheduler.runCurrent()
            onAllNodes(hasClickAction() and (hasText(name) or hasContentDescription(name)))
                .fetchSemanticsNodes().isNotEmpty()
        }
        settle()
    }

    /** Runs what the logics have queued, like the main thread of the app does between frames. */
    internal fun SkikoComposeUiTest.settle() {
        repeat(SETTLE_ROUNDS) {
            queue.scheduler.runCurrent()
            waitForIdle()
        }
    }

    internal fun SkikoComposeUiTest.tap(name: String) {
        press(name)
        settle()
    }

    /** What the back button and the Esc key do; `false` when nobody takes it and the platform closes the app. */
    internal fun SkikoComposeUiTest.goBack(): Boolean = back.back().also { settle() }

    private val repositories = module {
        single<AppDispatchers> { FakeAppDispatchers(queue) }
        single<IntentNavigator> { intentNavigator }
        single<WallpaperRepository> { wallpaperRepository }
        single { DeviceClock(FakeTimeProvider(), FakeTimeZoneProvider(), FakeClockFormat()) }
        single<ShareManager> { shareManager }
        // A weak device has no blur: here it would take most of the time (see `screenTest`).
        single<SystemFeatures> { FakeSystemFeatures(deviceTier = DeviceTier.Low) }
        single<ClipboardManager> { FakeClipboardManager() }
        single<DownloadRepository> { downloadRepository }
        single<NotifierManager> { NotifierManagerImpl() }
        single<AuthRepository> { authRepository }
        single<ConnectivityRepository> { connectivityRepository }
        single<PhotoRepository> { FakePhotoRepository(feedPhotos) }
        single<SearchRepository> { FakeSearchRepository() }
        single<TopicRepository> { FakeTopicRepository() }
        single<CollectionRepository> { FakeCollectionRepository(allCollections) }
        single<UserRepository> { FakeUserRepository(currentUser = SampleData.currentUser) }
        single<RequestStatsRepository> { FakeRequestStatsRepository(SampleData.requestStats) }
        single<UserSettingsRepository> { settingsRepository }
        factory { ObserveUserSettingsUseCase(get(), get()) }
        factory { UpdateUserSettingsUseCase(get(), get()) }
    }

    private val logics = module {
        factory { (scope: CoroutineScope) -> NotifierManagerLogic(scope) }
        factory { RootGraphLogic(get(), get(), get(), get(), get(), get(), get(), get()) }
        factory { DownloadsLogic(get(), get()) }
        factory { SplashLogic(get()) }
        factory { AuthLogic(get()) }
        factory { MainGraphLogic() }
        factory { CollectionsLogic(get(), get()) }
        factory { (initialQuery: String) -> FeedLogic(initialQuery, get(), get(), get(), get(), get()) }
        factory { TopicsLogic(get(), get()) }
        factory { RandomLogic(get(), get()) }
        factory { SettingsLogic(get(), get(), get(), get(), get(), get()) }
        factory { (target: ProfileTarget) -> ProfileLogic(target, get(), get()) }
        factory { (collectionId: String) -> CollectionLogic(collectionId, get(), get(), get()) }
        factory { (photoId: String) ->
            PhotoLogic(photoId, get(), get(), get(), get(), get(), get(), get(), get(), get(), get())
        }
    }
}