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

abstract class BaseLogicCore<
    UiState : BaseContract.UiState,
    UiEvent : BaseContract.UiEvent,
    NavigateEvent : BaseNavigationEvent,
    ComponentEvent : BaseContract.ComponentEvent
    > : InstanceKeeper.Instance, KoinComponent {

    protected val dispatchers by inject<AppDispatchers>()

    protected val coroutineScope = CoroutineScope(SupervisorJob() + dispatchers.main)

    protected val intentNavigator by inject<IntentNavigator>()

    private val notifierManager by inject<NotifierManager>()

    private var retrySnackbar: NotifierModel? = null

    private val listFailures = ListRefreshFailures()

    val navigateBack: StateEventFlowWithContent<ScreenBackResult?>
        field = MutableStateEventFlowWithContent()

    val navigateEvent: StateEventFlowWithContent<NavigateEvent>
        field = MutableStateEventFlowWithContent()

    val componentEvents: StateEventFlowWithContent<ComponentEvent>
        field = MutableStateEventFlowWithContent()

    val baseUiState: StateFlow<BaseUiState>
        field = MutableStateFlow(BaseUiState())

    abstract val uiState: StateFlow<UiState>

    protected open val defaultBackResult: ScreenBackResult? = null

    /**
     * Runs once per logic (`retainedLogic`), which outlives a recreated component; the other callbacks follow the
     * lifecycle of the current component.
     */
    open fun onCreate() = Unit

    open fun onStart() = Unit

    open fun onResume() = Unit

    open fun onPause() = Unit

    open fun onStop() = Unit

    /** Only the current component is destroyed, the logic may live on. */
    open fun onLifecycleDestroy() = Unit

    protected fun sendComponentEvent(event: ComponentEvent) {
        componentEvents.trigger(event)
    }

    open fun navigateBack(result: ScreenBackResult? = null) {
        navigateBack.trigger(result ?: defaultBackResult)
    }

    protected fun navigate(event: NavigateEvent) {
        navigateEvent.trigger(event)
    }

    open fun obtainBackNavigationResult(result: ScreenBackResult?) = Unit

    open fun obtainBaseEvent(baseEvent: BaseContract.UiEvent) {
        when (baseEvent) {
            is BaseContract.UiEvent.NavigateBack -> navigateBack(defaultBackResult)
        }
    }

    open fun obtainUiEvent(event: UiEvent) = Unit

    /**
     * Failure of an action (`code/presentation.md` § Action failure), nothing is repeated by itself. A status from
     * [Error] shows its message and goes to [onTypedError]; 401 shows nothing; the exhausted request limit has no
     * repeat; any other failure offers "Try again", which runs [onRetry] or else the same [request] with the same
     * callbacks. [onError] gets every failure after it was handled.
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
     * The exhausted request limit gets no button: a repeat right away fails the same way. Offline the root shows
     * nothing of it: its own snackbar about the internet is up.
     */
    protected suspend fun showErrorWithRetry(error: ResponseError, onRetry: suspend () -> Unit) {
        if (error.type == ResponseErrorType.RateLimited) {
            notifierManager.showError(error)
        } else {
            showRetrySnackbar(error, onRetry)
        }
    }

    private suspend fun showRetrySnackbar(error: ResponseError, onRetry: suspend () -> Unit) {
        retrySnackbar = notifierManager.showWithAction(
            message = error.errorMessage(),
            actionLabel = getString(Res.string.common_retry)
        ) {
            coroutineScope.launch { onRetry() }
        }
    }

    /** Apart from [handleResponse] because an inline function cannot call itself on a repeat. */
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
     * `null` [error] with [hasItems] means the failure is over. A failure is shown once per list until then: a screen
     * recreated after a rotation reports it again. [onRetry] does not hold the list: the screen puts the press in its
     * state ([withListRetry]), and the failed list on screen repeats itself.
     */
    protected fun showListRefreshError(listKey: Long, error: ResponseError?, hasItems: Boolean, onRetry: () -> Unit) {
        val isNewFailure = listFailures.report(listKey, error, hasItems)
        if (isNewFailure && error != null) {
            coroutineScope.launch { showErrorWithRetry(error) { onRetry() } }
        }
    }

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

@PublishedApi
internal class ActionCallbacks<T, Error : ApiError>(
    val onSuccess: suspend (T) -> Unit,
    val onTypedError: suspend (Error) -> Unit,
    val onError: suspend (ResponseError) -> Unit,
    /** `null` to send the same request again. */
    val onRetry: (suspend () -> Unit)?
)