package org.kimoteru.wallify.feature.collections.presentation.ui.utils

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.adaptive.WindowType
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberIsShortWindow
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberWindowType
import org.kimoteru.wallify.core.designsystem.ui.glass.ScreenOverlay
import org.kimoteru.wallify.core.designsystem.ui.glass.ScreenPadding
import org.kimoteru.wallify.core.designsystem.ui.top_bar.DefaultTopBar
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.collection_new
import org.kimoteru.wallify.core.resources.generated.resources.nav_collections
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionsContract.UiEvent
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionsContract.UiState

@Composable
internal fun CollectionsBar(screenPadding: ScreenPadding) {
    val appTypography = AppTheme.typography

    DefaultTopBar(
        title = stringResource(Res.string.nav_collections),
        titleStyle = if (rememberIsShortWindow()) appTypography.h5.semiBold else appTypography.h2.bold,
        titleMaxLines = 1,
        paddingValues = screenPadding.startHeader
    )
}

@Composable
internal fun NewCollectionOverlay(uiState: UiState, obtainEvent: (UiEvent) -> Unit) {
    val isSheet = rememberWindowType() == WindowType.Compact

    uiState.form?.let { form ->
        ScreenOverlay {
            CollectionFormOverlay(
                isSheet = isSheet,
                title = stringResource(Res.string.collection_new),
                form = form,
                isSaving = uiState.isSaving,
                onChange = { change -> obtainEvent(UiEvent.UpdateForm(change)) },
                onSave = { obtainEvent(UiEvent.SaveForm) },
                onDismiss = { obtainEvent(UiEvent.HideForm) }
            )
        }
    }
}