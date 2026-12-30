package org.kimoteru.wallify.feature.photo.presentation.ui.utils

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.ui.adaptive.WindowType
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.fadeOnChange
import org.kimoteru.wallify.core.designsystem.ui.blur.screenCover
import org.kimoteru.wallify.core.designsystem.ui.full_screen_loader.DefaultFullScreenLoader
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassIconButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLevel
import org.kimoteru.wallify.core.designsystem.ui.glass.ScreenOverlay
import org.kimoteru.wallify.core.designsystem.ui.glass.rememberScreenPadding
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.designsystem.ui.layout.ErrorContentLayout
import org.kimoteru.wallify.core.designsystem.ui.top_bar.DefaultTopBar
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_back
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.PhotoImageUi
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiEvent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiState

/** The bar over the photo: only the way back. */
@Composable
internal fun PhotoTopBar(onBack: () -> Unit) {
    val screenPadding = rememberScreenPadding()

    DefaultTopBar(
        modifier = Modifier.screenCover(),
        paddingValues = screenPadding.startHeader,
        actionsLeft = {
            GlassIconButton(
                icon = AppIcons.Back,
                contentDescription = stringResource(Res.string.common_back),
                level = GlassLevel.Floating,
                onClick = onBack
            )
        }
    )
}

/** What fills the screen: the failure, the loader, or the photo with its facts beside it or on a sheet. */
@Composable
internal fun PhotoBody(
    image: PhotoImageUi?,
    uiState: UiState,
    hasPanelBeside: Boolean,
    sheetScroll: ScrollState,
    panelScroll: ScrollState,
    collections: Flow<PagingData<PhotoCollection>>,
    obtainEvent: (UiEvent) -> Unit
) {
    val isFailed = uiState.photo == null && !uiState.isLoading
    // A short fade hides the jump when the photo takes the place of the loader and when the sheet becomes a panel.
    val contentModifier = Modifier.fadeOnChange((image != null) to hasPanelBeside)

    when {
        isFailed -> ErrorContentLayout(error = uiState.error, onRetry = { obtainEvent(UiEvent.Retry) })

        image == null -> DefaultFullScreenLoader(modifier = Modifier.fillMaxSize())

        hasPanelBeside -> PhotoBesidePanelContent(
            modifier = contentModifier,
            photo = uiState.photo,
            image = image,
            uiState = uiState,
            scroll = panelScroll,
            collections = collections,
            obtainEvent = obtainEvent
        )

        else -> PhotoSheetContent(
            modifier = contentModifier,
            photo = uiState.photo,
            image = image,
            uiState = uiState,
            scroll = sheetScroll,
            collections = collections,
            obtainEvent = obtainEvent
        )
    }
}

/** What lies over the whole screen while it is open: the wallpaper setup and the form of an own photo. */
@Composable
internal fun PhotoOverlays(
    uiState: UiState,
    windowType: WindowType,
    obtainEvent: (UiEvent) -> Unit
) {
    val wallpaper = uiState.wallpaper
    val wallpaperImage = uiState.image

    if (wallpaper != null && wallpaperImage != null) {
        ScreenOverlay {
            WallpaperSetup(image = wallpaperImage, wallpaper = wallpaper, obtainEvent = obtainEvent)
        }
    }

    uiState.edit.form?.let { form ->
        ScreenOverlay {
            PhotoEditOverlay(
                isSheet = windowType == WindowType.Compact,
                form = form,
                isSaving = uiState.edit.isSaving,
                obtainEvent = obtainEvent
            )
        }
    }
}