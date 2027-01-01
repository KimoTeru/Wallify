package org.kimoteru.wallify.feature.photo.presentation.ui.utils

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.shimmer.ShimmerBox
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiEvent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiState

/** While the photo is read ([photo] is `null`), the image is on the screen already. */
@Composable
internal fun PhotoPanel(
    modifier: Modifier = Modifier,
    photo: Photo?,
    uiState: UiState,
    collections: Flow<PagingData<PhotoCollection>>,
    obtainEvent: (UiEvent) -> Unit
) {
    val appSize = AppTheme.size
    val appCorner = AppTheme.corner
    val appPadding = AppTheme.padding

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(appPadding.mediumSpecial)
    ) {
        if (photo == null) {
            listOf(appSize.avatar.large, appSize.control.height, appSize.avatar.profile).forEach { height ->
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(height),
                    shape = RoundedCornerShape(appCorner.medium)
                )
            }
        } else {
            photo.user?.let { user ->
                AuthorRow(name = user.name, avatar = uiState.author, onClick = { obtainEvent(UiEvent.OpenAuthor) })
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(appPadding.medium)
            ) {
                WallpaperButton(
                    modifier = Modifier.fillMaxWidth(),
                    stage = uiState.wallpaperStage,
                    onClick = { obtainEvent(UiEvent.ShowWallpaper) }
                )

                QuietActions(photo = photo, uiState = uiState, obtainEvent = obtainEvent)
            }

            PhotoDetails(photo = photo, uiState = uiState, collections = collections, obtainEvent = obtainEvent)
        }
    }
}