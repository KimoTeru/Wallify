package org.kimoteru.wallify.core.presentation.base

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.items
import com.arkivanov.decompose.router.stack.navigate
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.decompose.router.stack.popTo
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.backhandler.BackHandlerOwner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** A component that shows a stack of screens. */
interface BaseNavigationComponentCore<
    UiState : BaseContract.UiState,
    UiEvent : BaseContract.UiEvent,
    Child : BaseNavigationComponentCore.BaseNavigationChild,
    ComponentEvent : BaseContract.ComponentEvent
> : BackHandlerOwner, BaseComponentCore<UiState, UiEvent, ComponentEvent> {
    /** The screens that are open, the shown one on top. */
    val stack: Value<ChildStack<*, Child>>

    /** "Back" from the shown screen. */
    fun onBackClicked()

    /** Back to the screen at [toIndex] of the stack. */
    fun onBackClicked(toIndex: Int)

    /** A screen of the stack with its component. */
    interface BaseNavigationChild
}

/** Base of a navigation graph: keeps the stack and moves over it. */
abstract class BaseNavigationDefaultComponentCore<
    Child : BaseNavigationComponentCore.BaseNavigationChild,
    Config : BaseNavigationDefaultComponentCore.BaseNavigationConfig,
    Logic : BaseNavigationLogicCore<UiState, UiEvent, NavigateEvent, ComponentEvent>,
    UiState : BaseContract.UiState,
    UiEvent : BaseContract.UiEvent,
    NavigateEvent : BaseNavigationEvent,
    ComponentEvent : BaseContract.ComponentEvent
>(
    componentContext: ComponentContext,
    private val finishApp: (() -> Unit)? = null,
    private val navigateBackCallback: (() -> Unit)? = null
) : BaseDefaultComponentCore<Logic, UiState, UiEvent, NavigateEvent, ComponentEvent>(
    componentContext = componentContext,
    navigateBack = navigateBackCallback
),
    BaseNavigationComponentCore<UiState, UiEvent, Child, ComponentEvent> {

    /** Changes the stack of the graph. */
    protected val navigation = StackNavigation<Config>()
    protected abstract override val logic: Logic

    /** Makes the screen of [config]. */
    protected abstract fun child(
        config: Config,
        componentContext: ComponentContext
    ): Child

    /** Opens [configs] in place of the stack or, with [isNeedAdd], on top of it. */
    protected fun navigate(configs: List<Config>, isNeedAdd: Boolean = false) {
        if (configs.isNotEmpty()) {
            navigation.navigate { current ->
                if (isNeedAdd) current + configs else configs
            }
        }
    }

    /** Opens the screen of [config], or goes back to it if it is open already. */
    protected fun navigate(config: Config) {
        val configurations = stack.items.map { it.configuration }
        val existingIndex = configurations.indexOfFirst { it == config }
        if (existingIndex == -1) {
            navigation.navigate { it + config }
        } else {
            navigation.popTo(existingIndex)
        }
    }

    /** Leaves only the screen of [config], so "back" does not return to the closed ones. */
    protected fun navigateClearBackStack(config: Config) {
        navigation.navigate { listOf(config) }
    }

    override fun onBackClicked() {
        val hasBackStack = stack.value.backStack.isNotEmpty()

        when {
            hasBackStack -> navigation.pop()
            navigateBackCallback != null -> navigateBack(result = null)
            else -> finishApp?.invoke()
        }
    }

    override fun onBackClicked(toIndex: Int) {
        navigation.popTo(index = toIndex)
    }

    /** What names a screen of the stack and its arguments. */
    interface BaseNavigationConfig
}

/** Base of the logic of a graph: it only asks for screens and has nothing of its own to draw. */
abstract class BaseNavigationLogicCore<
    UiState : BaseContract.UiState,
    UiEvent : BaseContract.UiEvent,
    NavigationEvent : BaseNavigationEvent,
    ComponentEvent : BaseContract.ComponentEvent
> : BaseLogicCore<UiState, UiEvent, NavigationEvent, ComponentEvent>() {

    @Suppress("UNCHECKED_CAST")
    override val uiState: StateFlow<UiState> =
        MutableStateFlow(object : BaseContract.UiState {}) as StateFlow<UiState>
}