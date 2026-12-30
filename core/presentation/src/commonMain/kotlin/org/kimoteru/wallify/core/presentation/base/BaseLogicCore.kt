package org.kimoteru.wallify.core.presentation.base

import com.arkivanov.essenty.instancekeeper.InstanceKeeper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.flow.MutableStateEventFlowWithContent
import org.kimoteru.wallify.core.common.flow.StateEventFlowWithContent
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.common.response.ResponseErrorType
import org.kimoteru.wallify.core.platform.managers.intent.IntentNavigator
import org.kimoteru.wallify.core.presentation.base.BaseContract.BaseUiState
import org.kimoteru.wallify.core.presentation.base.navigation.ScreenBackResult
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.NotifierManager
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.model.NotifierModel
import org.kimoteru.wallify.core.presentation.errors.ApiError
import org.kimoteru.wallify.core.presentation.errors.ApiFailure
import org.kimoteru.wallify.core.presentation.errors.DefaultApiError
import org.kimoteru.wallify.core.presentation.errors.resolveApiFailure
import org.kimoteru.wallify.core.presentation.errors.toApiError
import org.kimoteru.wallify.core.presentation.extensions.errorMessage
import org.kimoteru.wallify.core.presentation.extensions.showError
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_retry
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** Base of the logic of a screen: its state, events, navigation and handling of failed actions. */
abstract class BaseLogicCore<
    UiState : BaseContract.UiState,
    UiEvent : BaseContract.UiEvent,
    NavigateEvent : BaseNavigationEvent,
    ComponentEvent : BaseContract.ComponentEvent
    > : InstanceKeeper.Instance, KoinComponent {

    /** Threads for the coroutines of the screen, replaced in tests. */
    protected val dispatchers by inject<AppDispatchers>()

    /** Runs the work of the screen; cancelled when the logic is destroyed. */
    protected val coroutineScope = CoroutineScope(SupervisorJob() + dispatchers.main)

    /** System actions (a link in the browser, the app settings) run straight from the logic, without the screen. */
    protected val intentNavigator by inject<IntentNavigator>()

    /** Shows the messages about failed actions. */
    private val notifierManager by inject<NotifierManager>()

    /** The snackbar with a repeat this logic showed last; it closes with the logic ([onDestroy]). */
    private var retrySnackbar: NotifierModel? = null

    /** Lists whose failed refresh is already in the snackbar ([showListRefreshError]). */
    private val listFailures = ListRefreshFailures()

    /** Asks the component to leave the screen, with a result for the previous one. */
    val navigateBack: StateEventFlowWithContent<ScreenBackResult?>
        field = MutableStateEventFlowWithContent()

    /** Asks the component to open another screen. */
    val navigateEvent: StateEventFlowWithContent<NavigateEvent>
        field = MutableStateEventFlowWithContent()

    /** One-time commands for the Ui of the screen. */
    val componentEvents: StateEventFlowWithContent<ComponentEvent>
        field = MutableStateEventFlowWithContent()

    /** State that every screen has, next to its own [uiState]. */
    val baseUiState: StateFlow<BaseUiState>
        field = MutableStateFlow(BaseUiState())

    /** What the Ui of the screen draws. */
    abstract val uiState: StateFlow<UiState>

    /** The result the screen leaves with when nobody gives another one. */
    protected open val defaultBackResult: ScreenBackResult? = null

    /**
     * Runs once, when the logic is created (`retainedLogic`), like the `init` of a ViewModel: the logic outlives a
     * recreated component. The other callbacks follow the lifecycle of the current component.
     */
    open fun onCreate() = Unit

    /** The screen became visible. */
    open fun onStart() = Unit

    /** The screen came to the front. */
    open fun onResume() = Unit

    /** The screen left the front. */
    open fun onPause() = Unit

    /** The screen is no longer visible. */
    open fun onStop() = Unit

    /** The current component is destroyed; the logic itself may live on. */
    open fun onLifecycleDestroy() = Unit

    /** Sends a one-time command to the Ui. */
    protected fun sendComponentEvent(event: ComponentEvent) {
        componentEvents.trigger(event)
    }

    /** Leaves the screen with [result] or [defaultBackResult]. */
    open fun navigateBack(result: ScreenBackResult? = null) {
        navigateBack.trigger(result ?: defaultBackResult)
    }

    /** Opens the screen of [event]. */
    protected fun navigate(event: NavigateEvent) {
        navigateEvent.trigger(event)
    }

    /** Takes the result of a screen that was opened from this one and has closed. */
    open fun obtainBackNavigationResult(result: ScreenBackResult?) = Unit

    /** Events that every screen has. */
    open fun obtainBaseEvent(baseEvent: BaseContract.UiEvent) {
        when (baseEvent) {
            is BaseContract.UiEvent.NavigateBack -> navigateBack(defaultBackResult)
        }
    }

    /** Events of this screen. */
    open fun obtainUiEvent(event: UiEvent) = Unit

    /**
     * Runs one action of the screen and handles its failure (`code/presentation.md` § Action failure). Nothing is
     * repeated by itself. A status from [Error] shows its message and goes to [onTypedError]; 401 shows nothing, the
     * data layer has already ended the session; the exhausted request limit shows its text without a repeat; any
     * other failure shows the text by the type of the error with "Try again", which runs [onRetry] or, without it,
     * the same [request] with the same callbacks (offline the root keeps its own snackbar instead). [onError] gets
     * every failure after it was handled, for the screen's own state.
     */
    protected suspend inline fun <T, reified Error> handleResponse(
        noinline request: suspend () -> Response<T>,
        noinline onSuccess: suspend (T) -> Unit = {},
        noinline onTypedError: suspend (Error) -> Unit = {},
        noinline onError: suspend (ResponseError) -> Unit = {},
        noinline onRetry: (suspend () -> Unit)? = null
    ) where Error : Enum<Error>, Error : ApiError = handleApiResponse(
        request = request,
        toTypedError = { code -> code.toApiError<Error>() },
        callbacks = ActionCallbacks(onSuccess, onTypedError, onError, onRetry)
    )

    /** [handleResponse] for an action without statuses of its own. */
    protected suspend fun <T> handleResponseDefault(
        request: suspend () -> Response<T>,
        onSuccess: suspend (T) -> Unit = {},
        onError: suspend (ResponseError) -> Unit = {},
        onRetry: (suspend () -> Unit)? = null
    ) = handleResponse<T, DefaultApiError>(
        request = request,
        onSuccess = onSuccess,
        onError = onError,
        onRetry = onRetry
    )

    /**
     * Shows [error] in the root snackbar with "Try again", which runs [onRetry] in the scope of this logic. The
     * exhausted request limit gets no button: a repeat right away fails the same way. Offline the root shows nothing
     * of it: its own snackbar about the internet is up.
     */
    protected suspend fun showErrorWithRetry(error: ResponseError, onRetry: suspend () -> Unit) {
        if (error.type == ResponseErrorType.RateLimited) {
            notifierManager.showError(error)
        } else {
            showRetrySnackbar(error, onRetry)
        }
    }

    /** The snackbar of [error] with the button of a repeat, kept to close it with the logic. */
    private suspend fun showRetrySnackbar(error: ResponseError, onRetry: suspend () -> Unit) {
        retrySnackbar = notifierManager.showWithAction(
            message = error.errorMessage(),
            actionLabel = getString(Res.string.common_retry)
        ) {
            coroutineScope.launch { onRetry() }
        }
    }

    /** The body of [handleResponse], apart from it because an inline function cannot call itself on a repeat. */
    @PublishedApi
    internal suspend fun <T, Error : ApiError> handleApiResponse(
        request: suspend () -> Response<T>,
        toTypedError: (Int) -> Error?,
        callbacks: ActionCallbacks<T, Error>
    ) {
        when (val response = request()) {
            is Response.Success -> callbacks.onSuccess(response.data)
            is Response.Error -> {
                val error = response.errorData
                showFailure(error, toTypedError(error.code), callbacks.onTypedError) {
                    repeatAction(request, toTypedError, callbacks)
                }
                callbacks.onError(error)
            }
        }
    }

    /** What "Try again" does: the repeat of the screen or, without it, the same request. */
    private suspend fun <T, Error : ApiError> repeatAction(
        request: suspend () -> Response<T>,
        toTypedError: (Int) -> Error?,
        callbacks: ActionCallbacks<T, Error>
    ) {
        val onRetry = callbacks.onRetry
        if (onRetry != null) {
            onRetry()
        } else {
            handleApiResponse(request, toTypedError, callbacks)
        }
    }

    /** Tells the user about [error] in the way its kind asks for. */
    private suspend fun <Error : ApiError> showFailure(
        error: ResponseError,
        typedError: Error?,
        onTypedError: suspend (Error) -> Unit,
        onRetry: suspend () -> Unit
    ) {
        when (val failure = resolveApiFailure(error, typedError)) {
            is ApiFailure.Typed -> {
                failure.error.message?.let { message -> notifierManager.showLong(getString(message)) }
                onTypedError(failure.error)
            }
            // The data layer ends the session on 401 itself, and the root shows the sign-in.
            is ApiFailure.SessionExpired -> Unit
            is ApiFailure.RateLimited -> notifierManager.showError(error)
            is ApiFailure.Retryable -> showErrorWithRetry(error, onRetry)
        }
    }

    /**
     * Shows a failed refresh of the list [listKey] over shown items (`RefreshErrorEffect`) with "Try again", which runs
     * [onRetry]; `null` [error] with [hasItems] means the failure of the list is over. A failure is shown once per
     * list until the list reports it over: the screen recreated after a rotation reports the same failure again.
     * [onRetry] does not hold the list: the screen puts the press in its state ([withListRetry]), and the failed
     * list on screen repeats itself.
     */
    protected fun showListRefreshError(listKey: Long, error: ResponseError?, hasItems: Boolean, onRetry: () -> Unit) {
        val isNewFailure = listFailures.report(listKey, error, hasItems)
        if (isNewFailure && error != null) {
            coroutineScope.launch { showErrorWithRetry(error) { onRetry() } }
        }
    }

    /** [retries] of the screen state with the failed list [list] added. */
    protected fun withListRetry(retries: Set<Long>, listKey: Long): Set<Long> =
        listFailures.addRetry(retries, listKey)

    override fun onDestroy() {
        // A repeat belongs to this screen: its snackbar must not stay over the next one. The repeat itself could not
        // run anyway, it is launched in the scope cancelled below.
        retrySnackbar?.let(notifierManager::dismiss)
        coroutineScope.cancel()
        super.onDestroy()
    }
}

/** What a screen does with the outcome of one action ([BaseLogicCore.handleResponse]). */
@PublishedApi
internal class ActionCallbacks<T, Error : ApiError>(
    /** Takes the answer. */
    val onSuccess: suspend (T) -> Unit,
    /** Takes a status the action knows. */
    val onTypedError: suspend (Error) -> Unit,
    /** Takes every failure after it was shown. */
    val onError: suspend (ResponseError) -> Unit,
    /** The repeat of the screen, `null` to send the same request again. */
    val onRetry: (suspend () -> Unit)?
)