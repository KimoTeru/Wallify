package org.kimoteru.wallify.core.presentation.components.units.notifier_manager.presentation.ui

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.kimoteru.wallify.core.common.flow.mapDistinctBy
import org.kimoteru.wallify.core.presentation.base.BaseComponentLogic
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.model.NotifierModel
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.presentation.ui.NotifierManagerContract.UiEvent
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.presentation.ui.NotifierManagerContract.UiState
import org.kimoteru.wallify.core.presentation.extensions.toMillis
import org.koin.core.annotation.Factory
import org.koin.core.annotation.InjectedParam
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.koin.core.parameter.parametersOf

/** A new logic of the snackbar for a root; [coroutineScope] is the one of that root. */
fun KoinComponent.getNotifierManagerLogic(coroutineScope: CoroutineScope): NotifierManagerLogic {
    return get { parametersOf(coroutineScope) }
}

/** Belongs to one root: the app reopened in the same process has a new root with its own [coroutineScope]. */
@Factory
class NotifierManagerLogic(
    @InjectedParam private val coroutineScope: CoroutineScope
) : BaseComponentLogic<UiState, UiEvent, Nothing>() {

    override val uiState: StateFlow<UiState>
        field = MutableStateFlow(UiState())

    init {
        coroutineScope.launch {
            uiState.mapDistinctBy { it.notifierModel }.collectLatest {
                it ?: return@collectLatest
                delay(it.duration.toMillis())
                updateNotifierModel(null)
            }
        }
    }

    override fun obtainUiEvent(event: UiEvent) {
        when (event) {
            is UiEvent.PerformAction -> performAction()
        }
    }

    /** Puts a snackbar on screen in place of the previous one. */
    fun show(notifierModel: NotifierModel) = updateNotifierModel(notifierModel)

    /** Closes whatever snackbar is on screen. */
    fun dismiss() = updateNotifierModel(null)

    /** Closes [notifierModel] only while it is the one on screen. */
    fun dismiss(notifierModel: NotifierModel) {
        if (uiState.value.notifierModel === notifierModel) updateNotifierModel(null)
    }

    /** The snackbar closes first: its action may show the next one (a repeat that failed again). */
    private fun performAction() {
        val notifierModel = uiState.value.notifierModel ?: return
        updateNotifierModel(null)
        notifierModel.onAction?.invoke()
    }

    /** Changes the snackbar of the state, `null` for none. */
    private fun updateNotifierModel(notifierModel: NotifierModel?) {
        uiState.update { it.copy(notifierModel = notifierModel) }
    }
}