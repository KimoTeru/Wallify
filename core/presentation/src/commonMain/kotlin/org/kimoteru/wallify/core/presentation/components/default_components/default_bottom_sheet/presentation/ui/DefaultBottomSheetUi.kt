package org.kimoteru.wallify.core.presentation.components.default_components.default_bottom_sheet.presentation.ui

import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.launch
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.blur.BlurLevel
import org.kimoteru.wallify.core.designsystem.ui.button.DefaultTextButton
import org.kimoteru.wallify.core.designsystem.ui.scroll.scrollIndicator
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.core.presentation.components.default_components.default_bottom_sheet.presentation.ui.DefaultBottomSheetContract.UiEvent
import org.kimoteru.wallify.core.presentation.components.default_components.default_bottom_sheet.presentation.ui.utils.SheetHeader
import org.kimoteru.wallify.core.presentation.components.default_components.default_bottom_sheet.presentation.ui.utils.SheetOverlay
import org.kimoteru.wallify.core.presentation.components.default_components.default_bottom_sheet.presentation.ui.utils.SheetSurface
import org.kimoteru.wallify.core.presentation.components.default_components.default_bottom_sheet.presentation.ui.utils.animateSheetOffset
import org.kimoteru.wallify.core.presentation.ui.PlatformBackHandler

interface DefaultBottomSheetContract : BaseContract {
    @Immutable
    data class UiState(
        val isVisible: Boolean = false,
        val offsetY: Dp = Dp.Hairline,
        val sheetHeight: Dp = Dp.Hairline,
        val isRefreshAnimatedOffset: Boolean = false,
        val isEnabledPrimaryButton: Boolean = true
    ) : BaseContract.UiState

    sealed interface UiEvent : BaseContract.UiEvent {
        data object Show : UiEvent
        data object Close : UiEvent

        /** A drag starts (`false`: the sheet follows the finger) or ends (`true`: it goes to an edge by itself). */
        data class UpdateIsRefreshAnimatedOffset(val isRefresh: Boolean) : UiEvent

        /** A positive [delta] is down the screen. */
        data class DragBy(val delta: Dp) : UiEvent
        data class UpdateSheetHeight(val height: Dp) : UiEvent
    }
}

@Composable
fun DefaultBottomSheet(
    modifier: Modifier = Modifier,
    uiState: DefaultBottomSheetContract.UiState,
    obtainUiEvent: (UiEvent) -> Unit,
    title: String? = null,
    primaryButtonText: String? = null,
    primaryButtonColor: Color = AppTheme.color.basic.primary,
    isEnabledPrimaryButton: Boolean = true,
    onPrimaryClick: (() -> Unit)? = null,
    includeBottomPadding: Boolean = true,
    contentPaddingValues: PaddingValues = PaddingValues(vertical = AppTheme.padding.largeSpecial),
    durationAnim: Int = AppTheme.durationAnim.small,
    blurLevel: BlurLevel = BlurLevel.Medium,
    content: LazyListScope.(onRequestScroll: () -> Unit) -> Unit
) {
    // Kept above the sheet: the list stays where it was scrolled after the sheet is closed and opened again.
    val scrollState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val offsetY = animateSheetOffset(uiState = uiState, obtainUiEvent = obtainUiEvent)

    PlatformBackHandler(enabled = uiState.isVisible) {
        obtainUiEvent(UiEvent.Close)
    }

    SheetOverlay(uiState = uiState, offsetY = offsetY, blurLevel = blurLevel, durationAnim = durationAnim) {
        SheetSurface(uiState, offsetY, includeBottomPadding, obtainUiEvent) {
            Column(
                modifier = Modifier
                    .navigationBarsPadding()
                    .fillMaxWidth()
            ) {
                SheetHeader(title = title, onClose = { obtainUiEvent(UiEvent.Close) })

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .padding(contentPaddingValues)
                        .scrollIndicator(scrollState)
                ) {
                    LazyColumn(modifier = modifier, state = scrollState) {
                        content(this) {
                            coroutineScope.launch { scrollState.animateScrollBy(Int.MAX_VALUE.toFloat()) }
                        }
                    }
                }

                if (primaryButtonText != null && onPrimaryClick != null) {
                    DefaultTextButton(
                        modifier = Modifier
                            .fillMaxWidth()
                            .imePadding(),
                        text = primaryButtonText,
                        backgroundColor = primaryButtonColor,
                        enabled = isEnabledPrimaryButton && uiState.isEnabledPrimaryButton,
                        onClick = onPrimaryClick
                    )
                }
            }
        }
    }
}