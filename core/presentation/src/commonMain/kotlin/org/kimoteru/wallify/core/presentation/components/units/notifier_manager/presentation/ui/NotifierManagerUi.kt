package org.kimoteru.wallify.core.presentation.components.units.notifier_manager.presentation.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassSnackbar
import org.kimoteru.wallify.core.designsystem.ui.haptic.Haptic
import org.kimoteru.wallify.core.designsystem.ui.haptic.LocalHaptics
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.model.NotifierModel
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.presentation.ui.NotifierManagerContract.UiEvent
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.presentation.ui.NotifierManagerContract.UiState
import org.kimoteru.wallify.core.presentation.extensions.toSnackbarDuration

/** State and events of the snackbar of the root. */
interface NotifierManagerContract {
    /** The snackbar on screen, `null` for none. */
    @Immutable
    data class UiState(
        val notifierModel: NotifierModel? = null
    ) : BaseContract.UiState

    /** What the user did with the snackbar. */
    sealed interface UiEvent : BaseContract.UiEvent {
        /** The button of the snackbar was pressed. */
        data object PerformAction : UiEvent
    }
}

/** Carries the whole [model]: the host still draws the snackbar while it leaves, when the state has forgotten it. */
private class NotifierVisuals(val model: NotifierModel) : SnackbarVisuals {
    override val message: String = model.message
    override val actionLabel: String? = model.actionLabel
    override val withDismissAction: Boolean = false
    override val duration: SnackbarDuration = model.duration.toSnackbarDuration()
}

/** Snackbar of the root over every screen, always drawn as [GlassSnackbar]. */
@Composable
fun NotifierManagerUi(
    modifier: Modifier = Modifier,
    uiState: UiState,
    obtainUiEvent: (UiEvent) -> Unit
) {
    val hostState = remember { SnackbarHostState() }

    val appZIndex = AppTheme.zIndex
    val appPadding = AppTheme.padding

    val haptics by rememberUpdatedState(LocalHaptics.current)

    LaunchedEffect(uiState.notifierModel) {
        val event = uiState.notifierModel
        hostState.currentSnackbarData?.dismiss()

        if (event != null && event.message.isNotBlank()) {
            when {
                event.imageUrl != null -> haptics.play(Haptic.Success)
                event.actionLabel != null -> haptics.play(Haptic.Failure)
            }
            hostState.showSnackbar(NotifierVisuals(event))
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(appZIndex.notifications)
    ) {
        SnackbarHost(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(appPadding.medium),
            hostState = hostState
        ) { data ->
            // The logic closes the snackbar and runs the action: the host only draws it.
            GlassSnackbar(
                message = data.visuals.message,
                imageUrl = (data.visuals as? NotifierVisuals)?.model?.imageUrl,
                actionLabel = data.visuals.actionLabel,
                onAction = { obtainUiEvent(UiEvent.PerformAction) }
            )
        }
    }
}