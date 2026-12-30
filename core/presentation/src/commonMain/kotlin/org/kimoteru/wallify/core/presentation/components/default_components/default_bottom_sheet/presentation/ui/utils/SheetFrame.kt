package org.kimoteru.wallify.core.presentation.components.default_components.default_bottom_sheet.presentation.ui.utils

import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.zIndex
import org.kimoteru.wallify.core.common.extensions.mapRange
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.HidingVerticalTopAnimated
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.animateDp
import org.kimoteru.wallify.core.designsystem.ui.blur.BlurLevel
import org.kimoteru.wallify.core.designsystem.ui.blur.blurBackdrop
import org.kimoteru.wallify.core.designsystem.ui.click.debouncedClickable
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIf
import org.kimoteru.wallify.core.presentation.components.default_components.default_bottom_sheet.presentation.ui.DefaultBottomSheetContract.UiEvent
import org.kimoteru.wallify.core.presentation.components.default_components.default_bottom_sheet.presentation.ui.DefaultBottomSheetContract.UiState

/**
 * How far the sheet is pushed down now: it follows the finger and, once let go, moves to an edge. At the bottom edge
 * it asks to close.
 */
@Composable
internal fun animateSheetOffset(
    uiState: UiState,
    obtainUiEvent: (UiEvent) -> Unit
): Dp {
    val appDurationAnim = AppTheme.durationAnim

    val animatedOffsetY = animateDp(
        targetValue = uiState.offsetY,
        animationSpec = tween(if (uiState.isRefreshAnimatedOffset) appDurationAnim.small else 0),
        finishedListener = {
            if (it >= uiState.sheetHeight) obtainUiEvent(UiEvent.Close)
        }
    )

    return if (uiState.isRefreshAnimatedOffset) animatedOffsetY else uiState.offsetY
}

/** The layer of the sheet over the screen: it blurs what is behind, the less the lower the sheet is. */
@Composable
internal fun SheetOverlay(
    uiState: UiState,
    offsetY: Dp,
    blurLevel: BlurLevel,
    durationAnim: Int,
    content: @Composable () -> Unit
) {
    val appAlpha = AppTheme.alpha
    val appZIndex = AppTheme.zIndex

    val alpha = offsetY.value.mapRange(
        fromMin = uiState.sheetHeight.value, fromMax = Dp.Hairline.value,
        toMin = 0f, toMax = appAlpha.full
    )

    HidingVerticalTopAnimated(
        modifier = Modifier
            .blurBackdrop(
                level = blurLevel,
                alpha = alpha
            )
            .debouncedClickable(enabled = false)
            .zIndex(appZIndex.bottomSheet),
        visible = uiState.isVisible,
        duration = durationAnim
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentAlignment = Alignment.BottomCenter
        ) {
            content()
        }
    }
}

/** The surface of the sheet: tells its height once, stands [offsetY] lower and is dragged with a finger. */
@Composable
internal fun SheetSurface(
    uiState: UiState,
    offsetY: Dp,
    includeBottomPadding: Boolean,
    obtainUiEvent: (UiEvent) -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val appSize = AppTheme.size
    val appColor = AppTheme.color
    val appCorner = AppTheme.corner
    val appPadding = AppTheme.padding
    val density = LocalDensity.current

    Column(
        modifier = Modifier
            .widthIn(max = appSize.panel.sheetMaxWidth)
            .fillMaxWidth()
            .applyIf(uiState.sheetHeight == Dp.Hairline) {
                onSizeChanged { obtainUiEvent(UiEvent.UpdateSheetHeight(with(density) { it.height.toDp() })) }
            }
            .offset(y = offsetY)
            .clip(RoundedCornerShape(topStart = appCorner.panel, topEnd = appCorner.panel))
            .background(appColor.basic.background)
            .dragSheet(obtainUiEvent)
            .padding(
                top = appPadding.smallSpecial,
                start = appPadding.medium,
                end = appPadding.medium,
                bottom = if (includeBottomPadding) appPadding.medium else Dp.Hairline
            ),
        content = content
    )
}

/** Moves the sheet with a finger; on release it goes to an edge. */
private fun Modifier.dragSheet(obtainUiEvent: (UiEvent) -> Unit): Modifier = pointerInput(Unit) {
    detectDragGestures(
        onDragStart = { obtainUiEvent(UiEvent.UpdateIsRefreshAnimatedOffset(false)) },
        onDragEnd = { obtainUiEvent(UiEvent.UpdateIsRefreshAnimatedOffset(true)) }
    ) { change, dragAmount ->
        obtainUiEvent(UiEvent.DragBy(dragAmount.y.toDp()))
        change.consume()
    }
}