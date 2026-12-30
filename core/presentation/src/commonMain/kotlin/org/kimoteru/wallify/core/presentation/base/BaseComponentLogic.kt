package org.kimoteru.wallify.core.presentation.base

import kotlin.reflect.KProperty
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.flow.MutableStateEventFlow
import org.kimoteru.wallify.core.common.flow.MutableStateEventFlowWithContent
import org.kimoteru.wallify.core.common.flow.StateEventFlow
import org.kimoteru.wallify.core.common.flow.StateEventFlowWithContent
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** Base of the logic of a part of a screen: a block with its own state and events. */
abstract class BaseComponentLogic<
    UiState : BaseContract.UiState,
    UiEvent : BaseContract.UiEvent,
    NavigateEvent : BaseNavigationEvent
> : KoinComponent {

    /** Threads for the coroutines of the block, replaced in tests. */
    protected val dispatchers by inject<AppDispatchers>()

    /** Asks the screen to close the block or to leave. */
    val navigateBack: StateEventFlow
        field = MutableStateEventFlow()

    /** Asks the screen to open another one. */
    val navigateEvent: StateEventFlowWithContent<NavigateEvent>
        field = MutableStateEventFlowWithContent()

    /** What the block draws. */
    abstract val uiState: StateFlow<UiState>

    /** Asks for the screen of [event]. */
    protected fun navigate(event: NavigateEvent) {
        navigateEvent.trigger(event)
    }

    /** Events that every block has. */
    fun obtainBaseEvent(baseEvent: BaseContract.UiEvent) {
        when (baseEvent) {
            is BaseContract.UiEvent.NavigateBack -> navigateBack.trigger()
        }
    }

    /** Events of this block. */
    open fun obtainUiEvent(event: UiEvent) = Unit
}

/** Keeps the block that a screen has now, if any, and follows its state for as long as [scope] runs. */
class LogicComponentHolder<T : BaseComponentLogic<UiState, *, *>, UiState : BaseContract.UiState>(
    private val scope: CoroutineScope
) {
    /** The block that is there now. */
    val logic: StateFlow<T?>
        field = MutableStateFlow<T?>(null)

    /** The state of that block, `null` without one. */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<UiState?> = logic
        .flatMapLatest { it?.uiState ?: flowOf(null) }
        .stateIn(scope, SharingStarted.Eagerly, null)

    /** Puts a new block in place of the old one, `null` to have none. */
    fun set(logic: T?) {
        this.logic.value = logic
    }

    /** The block that is there now. */
    fun get(): T? = logic.value
}

/** Lets a screen read and set the block of [holder] as a property of its own. */
class LogicComponentDelegate<T : BaseComponentLogic<UiState, *, *>, UiState : BaseContract.UiState>(
    private val holder: LogicComponentHolder<T, UiState>
) {
    /** Reads the block of the holder. */
    operator fun getValue(thisRef: Any?, property: KProperty<*>): T? = holder.get()

    /** Puts a block into the holder. */
    operator fun setValue(thisRef: Any?, property: KProperty<*>, value: T?) = holder.set(value)
}