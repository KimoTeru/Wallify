package org.kimoteru.wallify.feature.profile.presentation.ui.utils

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.icon.IconEdit
import org.kimoteru.wallify.core.designsystem.theme.icon.IconUpload
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.enteringBlock
import org.kimoteru.wallify.core.designsystem.ui.blur.GlassBackdrop
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassChip
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassIconButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassSegmentedControl
import org.kimoteru.wallify.core.designsystem.ui.glass.rememberScreenPadding
import org.kimoteru.wallify.core.designsystem.ui.image.ProgressiveAsyncImage
import org.kimoteru.wallify.core.designsystem.ui.shimmer.ShimmerBox
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.PhotoFilterChips
import org.kimoteru.wallify.core.presentation.photo.mosaicHeaderPadding
import org.kimoteru.wallify.core.presentation.photo.toDomain
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.profile_edit
import org.kimoteru.wallify.core.resources.generated.resources.profile_tab_collections
import org.kimoteru.wallify.core.resources.generated.resources.profile_tab_photos
import org.kimoteru.wallify.core.resources.generated.resources.profile_upload
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.Tab
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.UiEvent
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.UiState

@Composable
internal fun ProfileHeader(
    modifier: Modifier = Modifier,
    uiState: UiState,
    backdrop: PhotoCardUi?,
    obtainEvent: (UiEvent) -> Unit
) {
    val appPadding = AppTheme.padding

    Column(
        modifier = modifier
            .fillMaxWidth()
            .enteringBlock(),
        verticalArrangement = Arrangement.spacedBy(appPadding.mediumSpecial)
    ) {
        ProfileCover(uiState = uiState, backdrop = backdrop, obtainEvent = obtainEvent)

        ProfileFilters(
            modifier = Modifier.mosaicHeaderPadding(rememberScreenPadding().full),
            uiState = uiState,
            obtainEvent = obtainEvent
        )
    }
}

@Composable
private fun ProfileCover(uiState: UiState, backdrop: PhotoCardUi?, obtainEvent: (UiEvent) -> Unit) {
    val appSize = AppTheme.size
    val appCorner = AppTheme.corner
    val appPadding = AppTheme.padding

    val screenPadding = rememberScreenPadding()
    val isWaiting = uiState.user == null && (uiState.error == null || uiState.isLoading)

    GlassBackdrop(
        modifier = Modifier.fillMaxWidth(),
        backdrop = {
            ProgressiveAsyncImage(
                modifier = Modifier.fillMaxSize(),
                color = backdrop?.colorArgb?.let(::Color),
                lowUrl = backdrop?.lowImageUrl,
                highUrl = backdrop?.imageUrl
            )
        }
    ) {
        Column(modifier = Modifier.padding(top = screenPadding.top, bottom = appPadding.medium)) {
            ProfileActionsRow(isOwn = uiState.isOwn, obtainEvent = obtainEvent)

            val cardModifier = Modifier
                .padding(start = screenPadding.start, end = screenPadding.end)
                .fillMaxWidth()

            if (isWaiting) {
                ShimmerBox(
                    modifier = cardModifier.height(appSize.avatar.profile),
                    shape = RoundedCornerShape(appCorner.panel)
                )
            } else {
                ProfilePanel(modifier = cardModifier, uiState = uiState, obtainEvent = obtainEvent)
            }
        }
    }
}

/** The row over the card: as high as the buttons need and a bit more, so the photo is seen. */
@Composable
private fun ProfileActionsRow(isOwn: Boolean, obtainEvent: (UiEvent) -> Unit) {
    val appSize = AppTheme.size
    val appPadding = AppTheme.padding

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = rememberScreenPadding().headerEnd)
            .height(appSize.avatar.profile),
        horizontalArrangement = Arrangement.spacedBy(appPadding.small, Alignment.End)
    ) {
        if (isOwn) {
            GlassIconButton(
                icon = { IconEdit() },
                contentDescription = stringResource(Res.string.profile_edit),
                onClick = { obtainEvent(UiEvent.ShowEdit) }
            )

            GlassIconButton(
                icon = { IconUpload() },
                contentDescription = stringResource(Res.string.profile_upload),
                onClick = { obtainEvent(UiEvent.Upload) }
            )
        }
    }
}

@Composable
private fun ProfileFilters(
    modifier: Modifier = Modifier,
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    val appSize = AppTheme.size
    val appPadding = AppTheme.padding

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(appPadding.mediumSpecial)
    ) {
        GlassSegmentedControl(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .widthIn(max = appSize.panel.contentMaxWidth)
                .fillMaxWidth(),
            options = listOf(
                stringResource(Res.string.profile_tab_photos),
                stringResource(Res.string.profile_tab_collections)
            ),
            selectedIndex = uiState.selectedTab.ordinal,
            onSelect = { index -> obtainEvent(UiEvent.SelectTab(Tab.entries[index])) }
        )

        if (uiState.selectedTab == Tab.Photos) {
            PhotoFilterChips(
                modifier = Modifier.fillMaxWidth(),
                isCentered = true,
                orientations = uiState.orientations,
                selectedOrientation = uiState.orientation,
                onOrientationClick = { orientation -> obtainEvent(UiEvent.ToggleOrientation(orientation)) }
            ) {
                uiState.orders.forEach { order ->
                    GlassChip(
                        text = stringResource(order.label),
                        selected = order.toDomain() == uiState.order,
                        onClick = { obtainEvent(UiEvent.SelectOrder(order.toDomain())) }
                    )
                }
            }
        }
    }
}