package org.kimoteru.wallify.core.presentation.base

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.arkivanov.essenty.lifecycle.stop
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.platform.managers.intent.IntentNavigator
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.NotifierManager
import org.kimoteru.wallify.core.testing.fake.FakeAppDispatchers
import org.kimoteru.wallify.core.testing.fake.FakeIntentNavigator
import org.kimoteru.wallify.core.testing.fake.FakeNotifierManager
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

/** What every screen gets from its base, on the smallest screens there can be. */
@OptIn(ExperimentalCoroutinesApi::class)
class BaseComponentTest {

    /** Like the main thread: what a component starts in its constructor waits until the constructor is over. */
    private val dispatcher = StandardTestDispatcher()
    private val lifecycle = LifecycleRegistry()
    private val calls = mutableListOf<String>()

    @BeforeTest
    fun startKoinWithFakes() {
        startKoin {
            modules(
                module {
                    single<AppDispatchers> { FakeAppDispatchers(dispatcher) }
                    single<IntentNavigator> { FakeIntentNavigator() }
                    single<NotifierManager> { FakeNotifierManager() }
                }
            )
        }
    }

    @AfterTest
    fun stopKoinAfterTest() = stopKoin()

    @Test
    fun logicHearsTheLifeOfItsScreen() {
        TestComponent(DefaultComponentContext(lifecycle), calls)
        dispatcher.scheduler.runCurrent()

        lifecycle.resume()
        lifecycle.stop()
        lifecycle.destroy()

        assertEquals(listOf("create", "start", "resume", "pause", "stop", "destroy"), calls)
    }

    @Test
    fun screenTellsItsHostWhatTheLogicAsks() = runTest(dispatcher) {
        val component = TestComponent(DefaultComponentContext(lifecycle), calls)
        backgroundScope.launch { component.componentEvents.collectLatest { event -> calls += event.text } }

        runCurrent()

        component.obtainUiEvent(TestEvent.Go)
        runCurrent()
        component.obtainUiEvent(TestEvent.Tell)
        runCurrent()
        component.obtainBaseEvent(BaseContract.UiEvent.NavigateBack)
        runCurrent()
        component.navigateBack()

        assertEquals(listOf("create", "to photo", "told", "back", "back"), calls)
    }

    @Test
    fun graphOpensScreensAndComesBackToTheOnesItHas() {
        val graph = TestGraph(DefaultComponentContext(lifecycle), finishApp = { calls += "finish" })
        dispatcher.scheduler.runCurrent()
        lifecycle.resume()

        graph.open(TestConfig("photo"))
        graph.open(TestConfig("author"))
        assertEquals(listOf("feed", "photo", "author"), graph.names())

        graph.open(TestConfig("photo"))
        assertEquals(listOf("feed", "photo"), graph.names())

        graph.openAll(listOf(TestConfig("a"), TestConfig("b")), isNeedAdd = true)
        graph.openAll(emptyList())
        assertEquals(listOf("feed", "photo", "a", "b"), graph.names())

        graph.onBackClicked(toIndex = 1)
        graph.onBackClicked()
        assertEquals(listOf("feed"), graph.names())

        graph.openAll(listOf(TestConfig("c"), TestConfig("d")))
        assertEquals(listOf("c", "d"), graph.names())

        graph.openOnly(TestConfig("feed"))
        graph.onBackClicked()
        assertEquals(listOf("feed"), graph.names())
        assertEquals(listOf("finish"), calls)
    }

    @Test
    fun nestedGraphGoesBackToItsHostFromTheFirstScreen() {
        val graph = TestGraph(DefaultComponentContext(lifecycle), back = { calls += "back" })

        graph.onBackClicked()

        assertEquals(listOf("back"), calls)
    }

    @Test
    fun blockOfAScreenIsHeldWithItsState() = runTest(dispatcher) {
        val holder = LogicComponentHolder<TestBlock, TestState>(backgroundScope)
        var block by LogicComponentDelegate(holder)
        assertNull(block)
        assertNull(holder.uiState.value)

        val made = TestBlock()
        block = made
        runCurrent()
        assertEquals(made, block)
        assertEquals(TestState("block"), holder.uiState.value)

        backgroundScope.launch { made.navigateBack.collectLatest { calls += "back" } }
        backgroundScope.launch { made.navigateEvent.collectLatest { event -> calls += event.name } }
        runCurrent()
        made.obtainBaseEvent(BaseContract.UiEvent.NavigateBack)
        made.obtainUiEvent(TestEvent.Go)
        runCurrent()
        assertEquals(listOf("back", "photo"), calls)
    }

    @Test
    fun screenThatIsDoneSaysSoUntilItIsReset() {
        val delegate = ComponentCompletionDelegate()
        assertFalse(delegate.isCompleted.value)

        delegate.complete()
        assertTrue(delegate.isCompleted.value)

        delegate.reset()
        assertFalse(delegate.isCompleted.value)
    }

    private data class TestState(val text: String) : BaseContract.UiState

    private sealed interface TestEvent : BaseContract.UiEvent {
        data object Go : TestEvent
        data object Tell : TestEvent
    }

    private data class To(val name: String) : BaseNavigationEvent

    private data class Told(val text: String) : BaseContract.ComponentEvent

    private class TestLogic(private val calls: MutableList<String>) :
        BaseLogicCore<TestState, TestEvent, To, Told>() {

        override val uiState = MutableStateFlow(TestState("logic"))

        override fun onCreate() = note("create")
        override fun onStart() = note("start")
        override fun onResume() = note("resume")
        override fun onPause() = note("pause")
        override fun onStop() = note("stop")
        override fun onLifecycleDestroy() = note("destroy")

        override fun obtainUiEvent(event: TestEvent) = when (event) {
            TestEvent.Go -> navigate(To("photo"))
            TestEvent.Tell -> sendComponentEvent(Told("told"))
        }

        private fun note(call: String) {
            calls += call
        }
    }

    private class TestComponent(context: ComponentContext, private val calls: MutableList<String>) :
        BaseDefaultComponentCore<TestLogic, TestState, TestEvent, To, Told>(
            componentContext = context,
            navigateBack = { calls += "back" }
        ) {
        override val logic = retainedLogic { TestLogic(calls) }

        override fun obtainNavigateEvent(event: To) {
            calls += "to ${event.name}"
        }
    }

    private class TestBlock : BaseComponentLogic<TestState, TestEvent, To>() {
        override val uiState = MutableStateFlow(TestState("block"))

        override fun obtainUiEvent(event: TestEvent) = navigate(To("photo"))
    }

    private data class TestConfig(val name: String) : BaseNavigationDefaultComponentCore.BaseNavigationConfig

    private data class TestChild(val name: String) : BaseNavigationComponentCore.BaseNavigationChild

    private class GraphLogic : BaseNavigationLogicCore<TestState, TestEvent, To, Told>()

    private class TestGraph(
        context: ComponentContext,
        finishApp: (() -> Unit)? = null,
        back: (() -> Unit)? = null
    ) : BaseNavigationDefaultComponentCore<TestChild, TestConfig, GraphLogic, TestState, TestEvent, To, Told>(
        componentContext = context,
        finishApp = finishApp,
        navigateBackCallback = back
    ) {
        override val logic = retainedLogic { GraphLogic() }

        override val stack: Value<ChildStack<*, TestChild>> = childStack(
            source = navigation,
            serializer = null,
            initialConfiguration = TestConfig("feed"),
            childFactory = ::child
        )

        override fun child(config: TestConfig, componentContext: ComponentContext) = TestChild(config.name)

        fun open(config: TestConfig) = navigate(config)
        fun openAll(configs: List<TestConfig>, isNeedAdd: Boolean = false) = navigate(configs, isNeedAdd)
        fun openOnly(config: TestConfig) = navigateClearBackStack(config)
        fun names(): List<String> = stack.value.items.map { it.instance.name }
    }
}