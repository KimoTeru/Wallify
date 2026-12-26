package org.kimoteru.wallify.core.presentation.components.default_components.default_bottom_sheet.presentation.ui

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultBottomSheetLogicTest {

    @Test
    fun dragByAddsTheDeltaToTheCurrentOffset() {
        val logic = DefaultBottomSheetLogic()

        logic.dragBy(10.dp)
        logic.dragBy(5.dp)

        assertEquals(15.dp, logic.uiState.value.offsetY)
    }

    @Test
    fun dragByNeverMovesTheSheetAboveItsOpenPosition() {
        val logic = DefaultBottomSheetLogic()
        logic.dragBy(5.dp)

        logic.dragBy((-20).dp)

        assertEquals(Dp.Hairline, logic.uiState.value.offsetY)
    }

    @Test
    fun releaseBelowTheQuarterSnapsTheSheetOpen() {
        val logic = sheetWithHeight(100.dp)
        logic.dragBy(25.dp)

        logic.release()

        assertEquals(Dp.Hairline, logic.uiState.value.offsetY)
    }

    @Test
    fun releaseAboveTheQuarterSnapsTheSheetClosed() {
        val logic = sheetWithHeight(100.dp)
        logic.dragBy(26.dp)

        logic.release()

        assertEquals(100.dp, logic.uiState.value.offsetY)
    }

    private fun sheetWithHeight(height: Dp) = DefaultBottomSheetLogic().apply {
        obtainUiEvent(DefaultBottomSheetContract.UiEvent.UpdateSheetHeight(height))
    }

    private fun DefaultBottomSheetLogic.release() =
        obtainUiEvent(DefaultBottomSheetContract.UiEvent.UpdateIsRefreshAnimatedOffset(true))

    private fun DefaultBottomSheetLogic.dragBy(delta: Dp) =
        obtainUiEvent(DefaultBottomSheetContract.UiEvent.DragBy(delta))
}