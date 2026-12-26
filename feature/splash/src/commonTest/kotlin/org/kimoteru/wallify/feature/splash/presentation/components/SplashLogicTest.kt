package org.kimoteru.wallify.feature.splash.presentation.components

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.platform.managers.intent.IntentNavigator
import org.kimoteru.wallify.core.testing.fake.FakeAppDispatchers
import org.kimoteru.wallify.core.testing.fake.FakeIntentNavigator
import org.kimoteru.wallify.core.testing.fake.FakeSystemFeatures
import org.kimoteru.wallify.feature.splash.presentation.ui.SplashContract.UiEvent
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

@OptIn(ExperimentalCoroutinesApi::class)
class SplashLogicTest {

    private val dispatcher = UnconfinedTestDispatcher()

    @BeforeTest
    fun startKoinWithFakes() {
        startKoin {
            modules(
                module {
                    single<AppDispatchers> { FakeAppDispatchers(dispatcher) }
                    // Not used here, but the Koin compiler plugin checks what the base logic injects.
                    single<IntentNavigator> { FakeIntentNavigator() }
                }
            )
        }
    }

    @AfterTest
    fun stopKoinAfterTest() = stopKoin()

    @Test
    fun endOfTheAnimationGoesOnOnce() = runTest(dispatcher) {
        val logic = SplashLogic(FakeSystemFeatures())
        val events = mutableListOf<SplashNavigationEvent>()
        backgroundScope.launch { logic.navigateEvent.collectLatest { event -> events += event } }

        logic.obtainUiEvent(UiEvent.EndAnimation)

        assertEquals(listOf<SplashNavigationEvent>(SplashNavigationEvent.Next), events)
    }

    @Test
    fun screenKnowsAboutTheSplashOfTheSystemFromTheStart() {
        val logic = SplashLogic(FakeSystemFeatures(hasSystemSplash = true))

        assertTrue(logic.uiState.value.hasSystemSplash)
    }
}