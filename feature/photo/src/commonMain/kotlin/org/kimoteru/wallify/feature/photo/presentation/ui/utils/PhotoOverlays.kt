package org.kimoteru.wallify.feature.photo.presentation.ui.utils

import androidx.compose.runtime.Composable
import org.kimoteru.wallify.core.designsystem.ui.adaptive.WindowType
import org.kimoteru.wallify.core.designsystem.ui.glass.ScreenOverlay
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiEvent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiState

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