package org.kimoteru.wallify.feature.main.presentation.components

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.platform.managers.intent.IntentNavigator
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.Tab
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.UiEvent
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MainGraphLogicTest {

    @BeforeTest
    fun startKoinWithFakes() {
        startKoin {
            modules(
                module {
                    single<AppDispatchers> { FakeAppDispatchers() }
                    // Not used here, but the Koin compiler plugin checks what the base logic injects.
                    single<IntentNavigator> { FakeIntentNavigator() }
                }
            )
        }
    }

    @AfterTest
    fun stopKoinAfterTest() = stopKoin()

    @Test
    fun navigationIsVisibleAtStart() {
        val logic = MainGraphLogic()

        assertTrue(logic.uiState.value.isNavigationVisible)
    }

    @Test
    fun changeNavigationVisibilityHidesTheNavigation() {
        val logic = MainGraphLogic()

        logic.obtainUiEvent(UiEvent.ChangeNavigationVisibility(isVisible = false))

        assertFalse(logic.uiState.value.isNavigationVisible)
    }

    @Test
    fun selectTabShowsTheNavigationAgain() {
        val logic = MainGraphLogic()
        logic.obtainUiEvent(UiEvent.ChangeNavigationVisibility(isVisible = false))

        logic.obtainUiEvent(UiEvent.SelectTab(Tab.Topics))

        assertTrue(logic.uiState.value.isNavigationVisible)
    }
}

private class FakeIntentNavigator : IntentNavigator {
    override fun openAppSettings() = Unit

    override fun openNotificationSettings() = Unit

    override fun openUrl(url: String) = Unit
}

@OptIn(ExperimentalCoroutinesApi::class)
private class FakeAppDispatchers : AppDispatchers {
    private val dispatcher = UnconfinedTestDispatcher()

    override val io: CoroutineDispatcher = dispatcher
    override val main: CoroutineDispatcher = dispatcher
    override val default: CoroutineDispatcher = dispatcher
    override val unconfined: CoroutineDispatcher = dispatcher
}