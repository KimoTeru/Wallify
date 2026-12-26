package org.kimoteru.wallify.core.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.create
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.pause
import com.arkivanov.essenty.lifecycle.resume
import com.arkivanov.essenty.lifecycle.start
import com.arkivanov.essenty.lifecycle.stop
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.flow.MutableStateEventFlowWithContent
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.presentation.base.lifecycleOwner
import org.kimoteru.wallify.core.presentation.components.default_components.default_bottom_sheet.presentation.ui.DefaultBottomSheet
import org.kimoteru.wallify.core.presentation.components.default_components.default_bottom_sheet.presentation.ui.DefaultBottomSheetLogic
import org.kimoteru.wallify.core.presentation.components.description_clickable_text.presentation.ui.DescriptionClickableText
import org.kimoteru.wallify.core.presentation.components.description_clickable_text.presentation.ui.DescriptionClickableTextLogic
import org.kimoteru.wallify.core.presentation.components.description_clickable_text.presentation.ui.DescriptionClickableTextNavigationEvent
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.model.NotifierDuration
import org.kimoteru.wallify.core.presentation.extensions.collectAsEffect
import org.kimoteru.wallify.core.presentation.extensions.toMillis
import org.kimoteru.wallify.core.presentation.extensions.toSnackbarDuration
import org.kimoteru.wallify.core.presentation.photo.forScreen
import org.kimoteru.wallify.core.presentation.settings.ThemeModeUi
import org.kimoteru.wallify.core.presentation.settings.isDarkTheme
import org.kimoteru.wallify.core.testing.data.photoUrls
import org.kimoteru.wallify.core.testing.fake.FakeAppDispatchers
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

/** Longer than the debounce of the app's clicks. */
private const val PRESS_PAUSE_MILLIS = 320L

@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class SharedBlocksTest {

    private val dispatcher = UnconfinedTestDispatcher()

    @BeforeTest
    fun startKoinWithFakes() {
        // A lifecycle asks for the main thread, and there is none in a test.
        Dispatchers.setMain(dispatcher)
        startKoin { modules(module { single<AppDispatchers> { FakeAppDispatchers(dispatcher) } }) }
    }

    @AfterTest
    fun stopKoinAfterTest() {
        stopKoin()
        Dispatchers.resetMain()
    }

    @Test
    fun sheetIsClosedByItsCrossAndItsButtonWorks() {
        val logic = DefaultBottomSheetLogic()
        var presses = 0
        var scroll = {}

        blockTest(
            content = {
                Sheet(logic, onPrimaryClick = { presses++ }) { onRequestScroll -> scroll = onRequestScroll }
            }
        ) {
            onNodeWithText("Row 0").assertDoesNotExist()

            logic.open()
            waitForIdle()
            onNodeWithText("Row 0").assertIsDisplayed()

            press(onNodeWithText("Apply"))
            assertEquals(1, presses)
            logic.updatePrimaryButtonEnabled(false)
            waitForIdle()
            press(onNodeWithText("Apply"))
            assertEquals(1, presses)

            runOnIdle { scroll() }
            waitForIdle()
            onNodeWithText("Row 39").assertIsDisplayed()

            press(onNodeWithContentDescription("Close"))
            assertFalse(logic.uiState.value.isVisible)
        }
    }

    @Test
    fun sheetIsPulledAwayByTheFinger() {
        val logic = DefaultBottomSheetLogic()

        blockTest(content = { Sheet(logic) }) {
            logic.open()
            waitForIdle()

            drag(by = 60f)
            assertTrue(logic.uiState.value.isVisible)

            drag(by = 600f)
            assertFalse(logic.uiState.value.isVisible)
        }
    }

    @Test
    fun everyLinkOfTheConsentLeadsToItsPage() {
        val logic = DescriptionClickableTextLogic()
        val pages = mutableListOf<DescriptionClickableTextNavigationEvent>()
        val scope = CoroutineScope(dispatcher)
        scope.launch { logic.navigateEvent.collectLatest { page -> pages += page } }

        blockTest(
            content = {
                val state by logic.uiState.collectAsState()
                DescriptionClickableText(uiState = state, obtainEvent = logic::obtainUiEvent)
            }
        ) {
            listOf("Terms of Service", "Privacy Policy", "Subscription Terms", "By continuing").forEach { link ->
                val text = onNodeWithText("By continuing", substring = true)
                val place = text.placeOf(link)
                text.performTouchInput { click(place) }
                waitForIdle()
            }

            assertEquals(
                listOf(
                    DescriptionClickableTextNavigationEvent.TermsOfService,
                    DescriptionClickableTextNavigationEvent.PrivacyPolicy,
                    DescriptionClickableTextNavigationEvent.SubscriptionPolicy
                ),
                pages
            )
        }
    }

    @Test
    fun eventReachesTheScreenOnce() {
        val events = MutableStateEventFlowWithContent<String>()
        val heard = mutableListOf<String>()

        blockTest(content = { events.collectAsEffect { heard += it } }) {
            waitForIdle()
            events.trigger("saved")
            waitForIdle()

            assertEquals(listOf("saved"), heard)
        }
    }

    @Test
    fun chosenThemeIsStrongerThanTheSystem() {
        val dark = mutableMapOf<ThemeModeUi, Boolean>()

        blockTest(content = { ThemeModeUi.entries.forEach { dark[it] = it.isDarkTheme() } }) {
            assertEquals(true, dark[ThemeModeUi.Night])
            assertEquals(false, dark[ThemeModeUi.Day])
            assertTrue(ThemeModeUi.System in dark)
        }
    }

    @Test
    fun snackbarStaysAsLongAsItWasAsked() {
        assertEquals(
            listOf(SnackbarDuration.Short, SnackbarDuration.Long, SnackbarDuration.Indefinite),
            listOf(NotifierDuration.Short, NotifierDuration.Long, NotifierDuration.Indefinite)
                .map { it.toSnackbarDuration() }
        )
        assertTrue(NotifierDuration.Short.toMillis() < NotifierDuration.Long.toMillis())
        assertEquals(Long.MAX_VALUE, NotifierDuration.Indefinite.toMillis())
    }

    @Test
    fun photoOnTheWholeScreenIsOneStepLarger() {
        val urls = photoUrls("lake")

        assertEquals(
            listOf(urls.small, urls.regular, urls.large, urls.full),
            listOf(ImageQuality.Low, ImageQuality.Medium, ImageQuality.High, ImageQuality.Original)
                .map { urls.forScreen(it) }
        )
    }

    @Test
    fun lifecycleOfAComponentIsTheOneOfItsViews() {
        val lifecycle = LifecycleRegistry()
        val owner = lifecycle.lifecycleOwner()

        val states = listOf(
            LifecycleRegistry::create, LifecycleRegistry::start, LifecycleRegistry::resume,
            LifecycleRegistry::pause, LifecycleRegistry::stop, LifecycleRegistry::destroy
        ).map { step ->
            step(lifecycle)
            owner.lifecycle.currentState
        }

        assertEquals(
            listOf(
                Lifecycle.State.CREATED, Lifecycle.State.STARTED, Lifecycle.State.RESUMED,
                Lifecycle.State.STARTED, Lifecycle.State.CREATED, Lifecycle.State.DESTROYED
            ),
            states
        )
    }

    @Composable
    private fun Sheet(
        logic: DefaultBottomSheetLogic,
        onPrimaryClick: () -> Unit = {},
        onContent: (onRequestScroll: () -> Unit) -> Unit = {}
    ) {
        val state by logic.uiState.collectAsState()

        DefaultBottomSheet(
            uiState = state,
            obtainUiEvent = logic::obtainUiEvent,
            title = "Filters",
            primaryButtonText = "Apply",
            onPrimaryClick = onPrimaryClick
        ) { onRequestScroll ->
            onContent(onRequestScroll)
            items(40) { index -> Text("Row $index") }
        }
    }

    private fun blockTest(content: @Composable () -> Unit, block: ComposeUiTest.() -> Unit) = runComposeUiTest {
        setContent {
            AppTheme(languageTag = "en") {
                Box(modifier = Modifier.size(width = 400.dp, height = 700.dp)) { content() }
            }
        }

        block()
    }

    private fun ComposeUiTest.press(control: SemanticsNodeInteraction) {
        Thread.sleep(PRESS_PAUSE_MILLIS)
        control.performClick()
        waitForIdle()
    }

    /** By the title: the list under it scrolls by itself. */
    private fun ComposeUiTest.drag(by: Float) {
        onNodeWithText("Filters").performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(0f, by / 10)) }
            up()
        }
        waitForIdle()
    }

    private fun SemanticsNodeInteraction.placeOf(link: String): Offset {
        val layouts = mutableListOf<TextLayoutResult>()
        fetchSemanticsNode().config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(layouts)
        val layout = layouts.single()

        return layout.getBoundingBox(layout.layoutInput.text.text.indexOf(link) + 2).center
    }
}