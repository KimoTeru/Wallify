package org.kimoteru.wallify.feature.collections.presentation.ui.utils

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassIconButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLevel
import org.kimoteru.wallify.core.designsystem.ui.glass.ScreenPadding
import org.kimoteru.wallify.core.designsystem.ui.glass.glassSurface
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.collection_delete
import org.kimoteru.wallify.core.resources.generated.resources.collection_edit
import org.kimoteru.wallify.core.resources.generated.resources.common_back
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.UiEvent
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.UiState

/** Back, the title and, for the user's own collection, its change and removal. */
@Composable
internal fun CollectionBar(
    uiState: UiState,
    screenPadding: ScreenPadding,
    onBack: () -> Unit,
    obtainEvent: (UiEvent) -> Unit
) {
    val appPadding = AppTheme.padding

    // The bar floats over the photos without a background, so each part of it is glass of its own.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(screenPadding.startHeader),
        horizontalArrangement = Arrangement.spacedBy(appPadding.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlassIconButton(
            icon = AppIcons.Back,
            contentDescription = stringResource(Res.string.common_back),
            level = GlassLevel.Floating,
            onClick = onBack
        )

        Box(modifier = Modifier.weight(1f)) {
            uiState.collection?.let { collection -> CollectionTitle(collection.title) }
        }

        if (uiState.isOwn) OwnerActions(obtainEvent)
    }
}

/** The name of the collection on a glass pill. */
@Composable
private fun CollectionTitle(title: String) {
    val appSize = AppTheme.size
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    Box(
        modifier = Modifier
            .height(appSize.control.iconButton)
            .glassSurface(GlassLevel.Floating, CircleShape)
            .padding(horizontal = appPadding.medium),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            style = appTypography.h6.semiBold,
            color = appColor.text.title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** The change and the removal of the user's own collection. */
@Composable
private fun OwnerActions(obtainEvent: (UiEvent) -> Unit) {
    GlassIconButton(
        icon = AppIcons.Edit,
        contentDescription = stringResource(Res.string.collection_edit),
        level = GlassLevel.Floating,
        onClick = { obtainEvent(UiEvent.ShowEdit) }
    )

    GlassIconButton(
        icon = AppIcons.Delete,
        contentDescription = stringResource(Res.string.collection_delete),
        level = GlassLevel.Floating,
        onClick = { obtainEvent(UiEvent.ShowDelete) }
    )
}