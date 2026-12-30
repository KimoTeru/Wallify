package org.kimoteru.wallify.feature.photo.presentation.ui.utils

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.click.debouncedClickable
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcon
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.presentation.photo.AvatarUi
import org.kimoteru.wallify.core.presentation.photo.UserAvatar
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.photo_attribution
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiEvent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiState

/** The author, who opens their profile, and everything that is done with the photo. */
@Composable
internal fun PhotoSummary(
    modifier: Modifier = Modifier,
    photo: Photo,
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    val appPadding = AppTheme.padding

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(appPadding.mediumSpecial)
    ) {
        photo.user?.let { user ->
            AuthorRow(name = user.name, avatar = uiState.author, onClick = { obtainEvent(UiEvent.OpenAuthor) })
        }

        PhotoActions(photo = photo, uiState = uiState, obtainEvent = obtainEvent)
    }
}

/** Who made the photo; a press opens their profile. */
@Composable
private fun AuthorRow(
    name: String,
    avatar: AvatarUi?,
    onClick: () -> Unit
) {
    val appSize = AppTheme.size
    val appColor = AppTheme.color
    val appCorner = AppTheme.corner
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(appCorner.medium))
            .debouncedClickable(role = Role.Button, onClick = onClick)
            .padding(appPadding.small),
        horizontalArrangement = Arrangement.spacedBy(appPadding.mediumSpecial),
        verticalAlignment = Alignment.CenterVertically
    ) {
        avatar?.let { UserAvatar(avatar = avatar, size = appSize.avatar.large) }

        Text(
            modifier = Modifier.weight(1f),
            text = stringResource(Res.string.photo_attribution, name),
            style = appTypography.h5.semiBold,
            color = appColor.text.title,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        AppIcon(icon = AppIcons.ChevronRight, tint = appColor.text.subtitle, size = appSize.icon.medium)
    }
}