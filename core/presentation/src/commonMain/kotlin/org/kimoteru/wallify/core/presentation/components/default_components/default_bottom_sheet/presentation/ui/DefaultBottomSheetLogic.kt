package org.kimoteru.wallify.core.presentation.components.default_components.default_bottom_sheet.presentation.ui

import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import org.kimoteru.wallify.core.designsystem.extensions.quarter
import org.kimoteru.wallify.core.presentation.base.BaseComponentLogic
import org.kimoteru.wallify.core.presentation.components.default_components.default_bottom_sheet.presentation.ui.DefaultBottomSheetContract.UiEvent
import org.kimoteru.wallify.core.presentation.components.default_components.default_bottom_sheet.presentation.ui.DefaultBottomSheetContract.UiState
import org.koin.core.annotation.Factory
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.koin.core.parameter.parametersOf

/** A new logic of a bottom sheet for the screen that has one. */
fun KoinComponent.getDefaultBottomSheetLogic(): DefaultBottomSheetLogic {
    return get { parametersOf() }
}

/** Keeps whether the sheet is up and follows the finger that drags it. */
@Factory
class DefaultBottomSheetLogic : BaseComponentLogic<UiState, UiEvent, Nothing>() {

    override val uiState: StateFlow<UiState>
        field = MutableStateFlow(UiState())

    override fun obtainUiEvent(event: UiEvent) {
        when (event) {
            is UiEvent.Show -> open()
            is UiEvent.Close -> close()
            is UiEvent.DragBy -> dragBy(event.delta)
            is UiEvent.UpdateSheetHeight -> updateSheetHeight(event.height)
            is UiEvent.UpdateIsRefreshAnimatedOffset ->
                if (event.isRefresh) snapToEdge() else updateIsRefreshAnimatedOffset(false)
        }
    }

    /** Raises the sheet with its button enabled. */
    fun open() {
        uiState.update {
            it.copy(isVisible = true, offsetY = Dp.Hairline, isEnabledPrimaryButton = true)
        }
    }

    /** Hides the sheet. */
    fun close() {
        uiState.update {
            it.copy(
                isVisible = false,
                isRefreshAnimatedOffset = false
            )
        }
    }

    /** Lets the screen disable the button, for example while the form is not valid. */
    fun updatePrimaryButtonEnabled(enabled: Boolean) {
        uiState.update {
            it.copy(isEnabledPrimaryButton = enabled)
        }
    }

    /** Moves the sheet with the finger, never above its place. */
    private fun dragBy(delta: Dp) {
        uiState.update {
            it.copy(offsetY = (it.offsetY + delta).coerceAtLeast(Dp.Hairline))
        }
    }

    /** A sheet let go far enough down goes away, otherwise it comes back up. */
    private fun snapToEdge() {
        uiState.update {
            val target = if (it.offsetY > it.sheetHeight.quarter) it.sheetHeight else Dp.Hairline
            it.copy(isRefreshAnimatedOffset = true, offsetY = target)
        }
    }

    /** Keeps the measured height, from which the drag is judged. */
    private fun updateSheetHeight(height: Dp) {
        uiState.update {
            it.copy(sheetHeight = height)
        }
    }

    /** Turns the animation of the offset off while the finger drags the sheet. */
    private fun updateIsRefreshAnimatedOffset(isRefreshing: Boolean) {
        uiState.update {
            it.copy(isRefreshAnimatedOffset = isRefreshing)
        }
    }
}