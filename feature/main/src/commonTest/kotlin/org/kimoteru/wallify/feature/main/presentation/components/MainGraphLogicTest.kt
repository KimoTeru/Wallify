package org.kimoteru.wallify.feature.main.presentation.components

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.platform.managers.intent.IntentNavigator
import org.kimoteru.wallify.core.testing.fake.FakeAppDispatchers
import org.kimoteru.wallify.core.testing.fake.FakeIntentNavigator
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.Tab
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.UiEvent
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

@OptIn(ExperimentalCoroutinesApi::class)
class MainGraphLogicTest {

    private val dispatcher = StandardTestDispatcher()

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
    fun selectTabOpensTheTab() = runTest(dispatcher) {
        val logic = createLogic()
        val events = mutableListOf<MainGraphNavigationEvent>()
        backgroundScope.launch { logic.navigateEvent.collectLatest { event -> events += event } }

        logic.obtainUiEvent(UiEvent.SelectTab(Tab.Topics))
        runCurrent()

        assertEquals(listOf<MainGraphNavigationEvent>(MainGraphNavigationEvent.SelectTab(Tab.Topics)), events)
    }

    @Test
    fun downloadsAreOpenedByTheGraphOfTheTabs() = runTest(dispatcher) {
        val logic = createLogic()
        val events = mutableListOf<MainGraphNavigationEvent>()
        backgroundScope.launch { logic.navigateEvent.collectLatest { event -> events += event } }

        logic.obtainUiEvent(UiEvent.OpenDownloads)
        runCurrent()

        assertEquals(listOf<MainGraphNavigationEvent>(MainGraphNavigationEvent.OpenDownloads), events)
    }

    @Test
    fun railIsOneButtonUntilItIsOpened() {
        val logic = createLogic()
        assertFalse(logic.uiState.value.isRailExpanded)

        logic.obtainUiEvent(UiEvent.UpdateIsRailExpanded(isExpanded = true))
        assertTrue(logic.uiState.value.isRailExpanded)

        logic.obtainUiEvent(UiEvent.UpdateIsRailExpanded(isExpanded = false))
        assertFalse(logic.uiState.value.isRailExpanded)
    }

    @Test
    fun railFoldsOnceATabIsChosenOrShown() {
        val logic = createLogic()

        logic.obtainUiEvent(UiEvent.UpdateIsRailExpanded(isExpanded = true))
        logic.obtainUiEvent(UiEvent.SelectTab(Tab.Feed))
        assertFalse(logic.uiState.value.isRailExpanded)

        logic.obtainUiEvent(UiEvent.UpdateIsRailExpanded(isExpanded = true))
        logic.updateShownTab(Tab.Topics)
        assertFalse(logic.uiState.value.isRailExpanded)
    }

    private fun createLogic(): MainGraphLogic = MainGraphLogic().apply { onCreate() }
}