package org.kimoteru.wallify.feature.root.screens

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.backhandler.BackDispatcher
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import java.lang.reflect.Proxy
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.domain.repository.AuthRepository
import org.kimoteru.wallify.core.domain.repository.CollectionRepository
import org.kimoteru.wallify.core.domain.repository.ConnectivityRepository
import org.kimoteru.wallify.core.domain.repository.PhotoRepository
import org.kimoteru.wallify.core.domain.repository.RequestStatsRepository
import org.kimoteru.wallify.core.domain.repository.SearchRepository
import org.kimoteru.wallify.core.domain.repository.TopicRepository
import org.kimoteru.wallify.core.domain.repository.UserRepository
import org.kimoteru.wallify.core.domain.repository.UserSettingsRepository
import org.kimoteru.wallify.core.domain.usecase.settings.ObserveUserSettingsUseCase
import org.kimoteru.wallify.core.domain.usecase.settings.UpdateUserSettingsUseCase
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.model.stats.DailyRequests
import org.kimoteru.wallify.core.model.stats.RequestStats
import org.kimoteru.wallify.core.model.user.User
import org.kimoteru.wallify.core.platform.managers.intent.IntentNavigator
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.data.NotifierManagerImpl
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.NotifierManager
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.presentation.ui.NotifierManagerLogic
import org.kimoteru.wallify.feature.auth.presentation.components.AuthLogic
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

/** The whole app in memory: the real screens, logics and navigation over repositories with fixed answers. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class AppNavigationTest {

    private val queue = StandardTestDispatcher()
    private val session = MutableStateFlow(true)
    private val isOnline = MutableStateFlow(true)
    private val userSettings = MutableStateFlow(UserSettings.Default)
    private val back = BackDispatcher()

    @BeforeTest
    fun startKoinWithFixedAnswers() {
        startKoin { modules(repositories, logics) }
    }

    @AfterTest
    fun stopKoinAfterTest() = stopKoin()

    @Test
    fun splashOpensTheFeedOfASignedInUser() = appTest {
        waitForControl("Kim")

        control("All photos").assertIsSelected()
    }

    @Test
    fun splashOpensTheSignInWithoutASessionAndTheScreenFollowsIt() {
        session.value = false

        appTest {
            waitForControl("Sign in with Unsplash")

            session.value = true
            waitForControl("Kim")

            session.value = false
            waitForControl("Sign in with Unsplash")
        }
    }

    @Test
    fun everyTabOpensAndBackLeadsToTheFeed() = appTest {
        waitForControl("Kim")

        listOf("Curated", "Random", "Studio", "Settings").forEach { tab ->
            tap(tab)
            control(tab).assertIsSelected()

            assertTrue(goBack())
            control("All photos").assertIsSelected()
        }
    }

    @Test
    fun openedTabPressedAgainStaysOpen() = appTest {
        waitForControl("Kim")
        tap("Curated")

        tap("Curated")

        control("Curated").assertIsSelected()
    }

    @Test
    fun backFromTheFeedIsLeftToThePlatform() = appTest {
        waitForControl("Kim")

        assertFalse(goBack())
    }

    @Test
    fun photoAndItsAuthorOpenOverTheTabsAndCloseOneByOne() = appTest {
        waitForControl("Kim")

        tap("Kim")
        waitForControl("Photo by Jane Example on Unsplash")

        tap("Photo by Jane Example on Unsplash")
        waitForControl("Upload photo")

        tap("Back")
        waitForControl("Photo by Jane Example on Unsplash")

        assertTrue(goBack())
        waitForControl("All photos")
        control("All photos").assertIsSelected()
    }

    @Test
    fun everyWindowHasTheTabs() {
        TestWindow.entries.forEach { window ->
            stopKoin()
            startKoinWithFixedAnswers()

            appTest(window) {
                waitForControl("Kim")
                tap("Settings")

                control("Settings").assertIsSelected()
            }
        }
    }

    @Test
    fun dockHidesOnTheWayDownAndReturnsOnTheWayUp() = appTest {
        waitForControl("Kim")
        tap("Settings")

        onRoot().performTouchInput { swipeUp(startY = centerY, endY = 0f) }
        settle()
        onAllNodes(hasContentDescription("All photos")).assertCountEquals(0)

        onRoot().performTouchInput { swipeDown(startY = centerY, endY = bottom) }
        settle()
        control("All photos").assertIsDisplayed()
    }

    @Test
    fun chosenThemeIsSaved() = appTest(height = 2800f) {
        waitForControl("Kim")
        tap("Settings")

        tap("Night")

        control("Night").assertIsSelected()
        assertEquals("Night", userSettings.value.themeMode.name)
    }

    @Test
    fun lostConnectionIsToldUntilItReturns() = appTest {
        waitForControl("Kim")

        isOnline.value = false
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) {
            queue.scheduler.runCurrent()
            onAllNodes(hasText(NO_INTERNET)).fetchSemanticsNodes().isNotEmpty()
        }
        onNodeWithText(NO_INTERNET).assertIsDisplayed()

        isOnline.value = true
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) {
            queue.scheduler.runCurrent()
            onAllNodes(hasText(NO_INTERNET)).fetchSemanticsNodes().isEmpty()
        }
    }

    private fun appTest(
        window: TestWindow = TestWindow.Phone,
        height: Float = window.height,
        block: SkikoComposeUiTest.() -> Unit
    ) {
        val lifecycle = LifecycleRegistry()
        val root = DefaultRootGraphComponent(
            componentContext = DefaultComponentContext(lifecycle = lifecycle, backHandler = back),
            finishApp = {}
        )
        lifecycle.resume()

        screenTest(window = window, height = height, screen = { RootGraphUi(component = root) }, block = block)
    }

    private fun SkikoComposeUiTest.waitForControl(name: String) {
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) {
            queue.scheduler.runCurrent()
            onAllNodes(hasClickAction() and (hasText(name) or hasContentDescription(name)))
                .fetchSemanticsNodes().isNotEmpty()
        }
        settle()
    }

    /** Runs what the logics have queued, like the main thread of the app does between frames. */
    private fun SkikoComposeUiTest.settle() {
        repeat(SETTLE_ROUNDS) {
            queue.scheduler.runCurrent()
            waitForIdle()
        }
    }

    private fun SkikoComposeUiTest.tap(name: String) {
        press(name)
        settle()
    }

    /** What the back button and the Esc key do; `false` when nobody takes it and the platform closes the app. */
    private fun SkikoComposeUiTest.goBack(): Boolean = back.back().also { settle() }

    private val dispatchers = object : AppDispatchers {
        override val io = queue
        override val main = queue
        override val default = queue
        override val unconfined = queue
    }

    private val repositories = module {
        single<AppDispatchers> { dispatchers }
        single<IntentNavigator> { fixed("openUrl" to Unit) }
        single<NotifierManager> { NotifierManagerImpl() }
        single<AuthRepository> { fixed("isSignedIn" to session) }
        single<ConnectivityRepository> { fixed("isOnline" to isOnline, "start" to Unit, "stop" to Unit) }
        single<PhotoRepository> {
            fixed(
                "getPhotosFlow" to loaded(photo().copy(user = user().copy(name = "Kim"))),
                "getPhotoFlow" to flowOf(Resource.Success(photo())),
                "getRandomPhotos" to Response.Success(listOf(photo()))
            )
        }
        single<SearchRepository> { fixed() }
        single<TopicRepository> { fixed() }
        single<CollectionRepository> { fixed() }
        single<UserRepository> {
            fixed(
                "currentUser" to MutableStateFlow<User?>(user()),
                "currentUserLoadError" to MutableStateFlow<ResponseError?>(null),
                "uploadPageUrl" to "https://example.com/upload",
                "getUserFlow" to flowOf(Resource.Success(user()))
            )
        }
        single<RequestStatsRepository> {
            fixed("stats" to MutableStateFlow(RequestStats.Empty), "lastDays" to emptyList<DailyRequests>())
        }
        single<UserSettingsRepository> {
            object : UserSettingsRepository {
                override fun observe(): Flow<UserSettings> = userSettings

                override suspend fun get(): Response<UserSettings> = Response.Success(userSettings.value)

                override suspend fun update(change: (UserSettings) -> UserSettings): Response<UserSettings> =
                    Response.Success(change(userSettings.value).also { userSettings.value = it })
            }
        }
        factory { ObserveUserSettingsUseCase(get(), get()) }
        factory { UpdateUserSettingsUseCase(get(), get()) }
    }

    private val logics = module {
        factory { (scope: CoroutineScope) -> NotifierManagerLogic(scope) }
        factory { RootGraphLogic(get(), get(), get(), get(), get()) }
        factory { SplashLogic() }
        factory { AuthLogic(get()) }
        factory { MainGraphLogic() }
        factory { FeedLogic(get(), get(), get()) }
        factory { TopicsLogic(get(), get()) }
        factory { RandomLogic(get(), get()) }
        factory { SettingsLogic(get(), get(), get(), get(), get()) }
        factory { (target: ProfileTarget) -> ProfileLogic(target, get(), get(), get()) }
        factory { (photoId: String) -> PhotoLogic(photoId, get(), get(), get(), get()) }
    }

    /** An implementation of [T] that answers by the name of the called member; other flows are empty. */
    private inline fun <reified T : Any> fixed(vararg answers: Pair<String, Any>): T {
        val byName = answers.toMap()

        return Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ ->
            val name = method.name
            val property = name.removePrefix("get").replaceFirstChar { it.lowercase() }

            val isFlow = Flow::class.java.isAssignableFrom(method.returnType)

            byName[name] ?: byName[property] ?: if (isFlow) emptyFlow<Any>() else error("$name: no answer")
        } as T
    }

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L
        const val SETTLE_ROUNDS = 3
        const val NO_INTERNET = "No internet connection"
    }
}