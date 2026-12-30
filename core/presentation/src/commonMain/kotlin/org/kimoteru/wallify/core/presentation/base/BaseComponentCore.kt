package org.kimoteru.wallify.core.presentation.base

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.instancekeeper.retainedInstance
import com.arkivanov.essenty.lifecycle.coroutines.coroutineScope
import com.arkivanov.essenty.lifecycle.doOnDestroy
import com.arkivanov.essenty.lifecycle.doOnPause
import com.arkivanov.essenty.lifecycle.doOnResume
import com.arkivanov.essenty.lifecycle.doOnStart
import com.arkivanov.essenty.lifecycle.doOnStop
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.flow.MutableStateEventFlowWithContent
import org.kimoteru.wallify.core.common.flow.StateEventFlowWithContent
import org.kimoteru.wallify.core.presentation.base.BaseContract.BaseUiState
import org.kimoteru.wallify.core.presentation.base.navigation.ScreenBackResult
import org.kimoteru.wallify.core.presentation.extensions.collectAsEffect
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** What the Ui of a screen sees of its component: the state and the way to send events. */
interface BaseComponentCore<
    UiState : BaseContract.UiState,
    UiEvent : BaseContract.UiEvent,
    ComponentEvent : BaseContract.ComponentEvent
> {
    /** The state of the screen for drawing. */
    @Composable
    fun getUiState(): UiState

    /** The state every screen has, for drawing. */
    @Composable
    fun getBaseUiState(): BaseUiState = BaseUiState()

    /** Gives the one-time commands of the logic to the Ui. */
    @Composable
    fun collectComponentEvents(onEvent: (ComponentEvent) -> Unit) = Unit

    /** Events of this screen. */
    fun obtainUiEvent(event: UiEvent) = Unit

    /** Events that every screen has. */
    fun obtainBaseEvent(baseEvent: BaseContract.UiEvent) = Unit
}

/** Base of the component of a screen: ties its logic to the lifecycle and to navigation. */
abstract class BaseDefaultComponentCore<
    Logic : BaseLogicCore<UiState, UiEvent, NavigationEvent, ComponentEvent>,
    UiState : BaseContract.UiState,
    UiEvent : BaseContract.UiEvent,
    NavigationEvent : BaseNavigationEvent,
    ComponentEvent : BaseContract.ComponentEvent
>(
    componentContext: ComponentContext,
    private val navigateBack: (() -> Unit)? = null
) : ComponentContext by componentContext,
    BaseComponentCore<UiState, UiEvent, ComponentEvent>,
    KoinComponent {

    /** The logic of the screen, made by [retainedLogic]. */
    protected abstract val logic: Logic

    /** Threads for the coroutines of the component, replaced in tests. */
    protected val dispatchers by inject<AppDispatchers>()

    /** Runs while the component lives. */
    protected val coroutineScope = coroutineScope(SupervisorJob() + dispatchers.main)

    /** One-time commands of the logic on their way to the Ui. */
    val componentEvents: StateEventFlowWithContent<ComponentEvent>
        field = MutableStateEventFlowWithContent()

    init {
        coroutineScope.launch {
            logic.apply {
                doOnStart { onStart() }
                doOnResume { onResume() }
                doOnPause { onPause() }
                doOnStop { onStop() }
                doOnDestroy { onLifecycleDestroy() }
            }

            navigateBack?.let { callback ->
                launch {
                    logic.navigateBack.collectLatest {
                        callback()
                    }
                }
            }

            launch {
                logic.navigateEvent.collectLatest { event ->
                    obtainNavigateEvent(event)
                }
            }

            launch {
                logic.componentEvents.collectLatest { event ->
                    componentEvents.trigger(event)
                }
            }
        }
    }

    /** Leaves the screen; [result] is for the previous one. */
    fun navigateBack(result: ScreenBackResult? = null) {
        navigateBack?.invoke()
    }

    /**
     * The logic of the screen, kept across configuration changes like a ViewModel. [factory] runs only when there is
     * no kept instance yet, so [BaseLogicCore.onCreate] runs there, once per logic, and not on every recreated
     * component.
     */
    protected inline fun <reified L : Logic> retainedLogic(factory: () -> L): L =
        retainedInstance { factory().apply { onCreate() } }

    @Composable
    override fun getUiState(): UiState {
        val uiState by logic.uiState.collectAsState()
        return uiState
    }

    @Composable
    override fun getBaseUiState(): BaseUiState {
        val baseUiState by logic.baseUiState.collectAsState()
        return baseUiState
    }

    /** Opens the screen the logic asked for. */
    protected open fun obtainNavigateEvent(event: NavigationEvent) = Unit

    override fun obtainUiEvent(event: UiEvent) = logic.obtainUiEvent(event)

    override fun obtainBaseEvent(baseEvent: BaseContract.UiEvent) = logic.obtainBaseEvent(baseEvent)

    @Composable
    override fun collectComponentEvents(onEvent: (ComponentEvent) -> Unit) {
        componentEvents.collectAsEffect { event ->
            onEvent(event)
        }
    }
}