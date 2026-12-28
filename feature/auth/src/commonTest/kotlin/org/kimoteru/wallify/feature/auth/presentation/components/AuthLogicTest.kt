package org.kimoteru.wallify.feature.auth.presentation.components

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.platform.managers.intent.IntentNavigator
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.NotifierManager
import org.kimoteru.wallify.core.testing.fake.FakeAppDispatchers
import org.kimoteru.wallify.core.testing.fake.FakeAuthRepository
import org.kimoteru.wallify.core.testing.fake.FakeIntentNavigator
import org.kimoteru.wallify.core.testing.fake.FakeNotifierManager
import org.kimoteru.wallify.feature.auth.presentation.ui.AuthContract.UiEvent
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

@OptIn(ExperimentalCoroutinesApi::class)
class AuthLogicTest {

    private val dispatcher = StandardTestDispatcher()
    private val authRepository = FakeAuthRepository()
    private val notifierManager = FakeNotifierManager()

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
    }

    @AfterTest
    fun stopKoinAfterTest() = stopKoin()

    @Test
    fun screenWaitsForTheBrowserUntilTheAnswer() = runTest(dispatcher) {
        val answer = CompletableDeferred<Response<Boolean>>()
        authRepository.answer = { answer.await() }
        val logic = AuthLogic(authRepository)
        assertFalse(logic.uiState.value.isSigningIn)

        logic.obtainUiEvent(UiEvent.SignIn)
        runCurrent()
        assertTrue(logic.uiState.value.isSigningIn)

        answer.complete(Response.Success(true))
        runCurrent()
        assertFalse(logic.uiState.value.isSigningIn)
    }

    @Test
    fun secondPressDoesNotOpenAnotherBrowserPage() = runTest(dispatcher) {
        authRepository.answer = { awaitCancellation() }
        val logic = AuthLogic(authRepository)

        logic.obtainUiEvent(UiEvent.SignIn)
        logic.obtainUiEvent(UiEvent.SignIn)
        runCurrent()

        assertEquals(1, authRepository.signInCalls)
    }

    @Test
    fun cancelStopsWaitingAndAllowsAnotherTry() = runTest(dispatcher) {
        authRepository.answer = { awaitCancellation() }
        val logic = AuthLogic(authRepository)
        logic.obtainUiEvent(UiEvent.SignIn)
        runCurrent()

        logic.obtainUiEvent(UiEvent.CancelSignIn)
        runCurrent()
        assertFalse(logic.uiState.value.isSigningIn)

        logic.obtainUiEvent(UiEvent.SignIn)
        runCurrent()
        assertTrue(logic.uiState.value.isSigningIn)
        assertEquals(2, authRepository.signInCalls)
    }

    @Test
    fun userWhoDeclinedSeesNoError() = runTest(dispatcher) {
        authRepository.answer = { Response.Success(false) }
        val logic = AuthLogic(authRepository)

        logic.obtainUiEvent(UiEvent.SignIn)
        runCurrent()

        assertFalse(logic.uiState.value.isSigningIn)
        assertTrue(notifierManager.shown.value.isEmpty())
    }

    @Test
    fun rejectedCodeIsNamedWithoutARepeat() = runTest(dispatcher) {
        authRepository.answer = { Response.Error(ResponseError(message = "invalid_grant", code = 400)) }
        val logic = AuthLogic(authRepository)

        logic.obtainUiEvent(UiEvent.SignIn)

        assertNull(notifierManager.awaitShown().onAction)
        runCurrent()
        assertFalse(logic.uiState.value.isSigningIn)
    }

    @Test
    fun repeatAfterAServerErrorIsANewSignIn() = runTest(dispatcher) {
        authRepository.answer = { Response.Error(ResponseError(message = "down", code = 500)) }
        val logic = AuthLogic(authRepository)
        logic.obtainUiEvent(UiEvent.SignIn)
        val repeat = assertNotNull(notifierManager.awaitShown().onAction)
        runCurrent()
        authRepository.answer = { Response.Success(true) }

        repeat()
        runCurrent()

        assertEquals(2, authRepository.signInCalls)
        assertEquals(1, notifierManager.shown.value.size)
    }
}