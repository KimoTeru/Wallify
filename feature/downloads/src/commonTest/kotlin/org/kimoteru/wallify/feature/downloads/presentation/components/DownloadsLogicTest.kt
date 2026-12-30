package org.kimoteru.wallify.feature.downloads.presentation.components

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.model.download.DownloadStatus
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.platform.managers.intent.IntentNavigator
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.NotifierManager
import org.kimoteru.wallify.core.testing.data.photo
import org.kimoteru.wallify.core.testing.fake.FakeAppDispatchers
import org.kimoteru.wallify.core.testing.fake.FakeDownloadRepository
import org.kimoteru.wallify.core.testing.fake.FakeIntentNavigator
import org.kimoteru.wallify.core.testing.fake.FakeNotifierManager
import org.kimoteru.wallify.feature.downloads.presentation.ui.DownloadsContract.UiEvent
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

@OptIn(ExperimentalCoroutinesApi::class)
class DownloadsLogicTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val notifierManager = FakeNotifierManager()
    private val repository = FakeDownloadRepository()

    @BeforeTest
    fun startKoinWithFakes() {
        startKoin {
            modules(
                module {
                    single<AppDispatchers> { FakeAppDispatchers(dispatcher) }
                    single<IntentNavigator> { FakeIntentNavigator() }
                    single<NotifierManager> { notifierManager }
                }
            )
        }
        repository.start(photo("lake"), ImageQuality.High)
        repository.start(photo("sea"), ImageQuality.High)
        repository.change("lake-High") { copy(status = DownloadStatus.Done) }
    }

    @AfterTest
    fun stopKoinAfterTest() = stopKoin()

    @Test
    fun listFollowsTheDownloads() = runTest(dispatcher) {
        val logic = createLogic()
        assertTrue(logic.uiState.value.hasEnded)

        logic.obtainUiEvent(UiEvent.RemoveEnded)
        assertEquals(listOf("sea-High"), logic.uiState.value.downloads.map { it.id })
        assertFalse(logic.uiState.value.hasEnded)

        logic.obtainUiEvent(UiEvent.Remove("sea-High"))
        assertTrue(logic.uiState.value.downloads.isEmpty())
    }

    @Test
    fun everyPressReachesItsDownload() = runTest(dispatcher) {
        val logic = createLogic()
        val navigation = mutableListOf<DownloadsNavigationEvent>()
        backgroundScope.launch { logic.navigateEvent.collectLatest { event -> navigation += event } }

        logic.obtainUiEvent(UiEvent.OpenFile("lake-High"))
        logic.obtainUiEvent(UiEvent.RevealFile("lake-High"))
        logic.obtainUiEvent(UiEvent.OpenPhoto("sea"))

        assertEquals(listOf("lake-High"), repository.opened)
        assertEquals(listOf("lake-High"), repository.revealed)
        assertEquals(listOf<DownloadsNavigationEvent>(DownloadsNavigationEvent.OpenPhoto("sea")), navigation)
    }

    @Test
    fun goneFileIsTold() = runTest(dispatcher) {
        repository.hasLostFiles = true

        createLogic().obtainUiEvent(UiEvent.OpenFile("lake-High"))

        notifierManager.awaitShown()
    }

    private fun createLogic() = DownloadsLogic(
        repository = FakeDownloadsScreenRepository(repository),
        notifierManager = notifierManager
    ).apply { onCreate() }
}