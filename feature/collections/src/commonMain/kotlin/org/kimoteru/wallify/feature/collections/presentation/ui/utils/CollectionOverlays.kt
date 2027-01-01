package org.kimoteru.wallify.feature.collections.presentation.ui.utils

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.ui.adaptive.WindowType
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberWindowType
import org.kimoteru.wallify.core.designsystem.ui.glass.ScreenOverlay
import org.kimoteru.wallify.core.presentation.ui.ConfirmOverlay
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.collection_delete
import org.kimoteru.wallify.core.resources.generated.resources.collection_delete_description
import org.kimoteru.wallify.core.resources.generated.resources.collection_delete_title
import org.kimoteru.wallify.core.resources.generated.resources.collection_edit
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.UiEvent
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.UiState

@Composable
internal fun CollectionOverlays(uiState: UiState, obtainEvent: (UiEvent) -> Unit) {
    val isSheet = rememberWindowType() == WindowType.Compact

    uiState.form?.let { form ->
        ScreenOverlay {
            CollectionFormOverlay(
                isSheet = isSheet,
                title = stringResource(Res.string.collection_edit),
                form = form,
                isSaving = uiState.isSaving,
                onChange = { change -> obtainEvent(UiEvent.UpdateForm(change)) },
                onSave = { obtainEvent(UiEvent.SaveEdit) },
                onDismiss = { obtainEvent(UiEvent.HideEdit) }
            )
        }
    }

    if (uiState.isVisibleDelete) {
        ScreenOverlay {
            ConfirmOverlay(
                isSheet = isSheet,
                title = stringResource(Res.string.collection_delete_title),
                description = stringResource(Res.string.collection_delete_description),
                confirmText = stringResource(Res.string.collection_delete),
                onConfirm = { obtainEvent(UiEvent.Delete) },
                onDismiss = { obtainEvent(UiEvent.HideDelete) }
            )
        }
    }
}