package org.kimoteru.wallify.feature.profile.presentation.ui.utils

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.common.extensions.toCompactString
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButtonStyle
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassSegmentedControl
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassStat
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.designsystem.ui.layout.ErrorContentLayout
import org.kimoteru.wallify.core.designsystem.ui.shimmer.ShimmerBox
import org.kimoteru.wallify.core.model.stats.Statistics
import org.kimoteru.wallify.core.model.user.User
import org.kimoteru.wallify.core.presentation.photo.AvatarUi
import org.kimoteru.wallify.core.presentation.photo.UserAvatar
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.profile_edit
import org.kimoteru.wallify.core.resources.generated.resources.profile_stat_collections
import org.kimoteru.wallify.core.resources.generated.resources.profile_stat_downloads
import org.kimoteru.wallify.core.resources.generated.resources.profile_stat_photos
import org.kimoteru.wallify.core.resources.generated.resources.profile_tab_collections
import org.kimoteru.wallify.core.resources.generated.resources.profile_tab_photos
import org.kimoteru.wallify.core.resources.generated.resources.profile_upload
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.Tab
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.UiEvent
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.UiState

/** Avatar, name, short bio, counters and the tab switch of a profile. */
@Composable
internal fun ProfileHeader(
    modifier: Modifier = Modifier,
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    val appCorner = AppTheme.corner
    val appPadding = AppTheme.padding
    val appSize = AppTheme.size

    val user = uiState.user

    // On a wide window the header stays as wide as a text screen instead of stretching over the whole grid.
    Column(
        modifier = modifier
            .widthIn(max = appSize.panel.contentMaxWidth)
            .fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(appPadding.medium)
    ) {
        if (user == null) {
            if (uiState.error != null && !uiState.isLoading) {
                // Without the user the profile has nothing to show: the failure takes the place of the header.
                ErrorContentLayout(
                    error = uiState.error,
                    onRetry = { obtainEvent(UiEvent.Retry) }
                )
            } else {
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(appSize.avatar.profile),
                    shape = RoundedCornerShape(appCorner.large + appCorner.smallSpecial)
                )
            }
        } else {
            ProfileAbout(
                user = user,
                avatar = uiState.avatar,
                subtitle = uiState.userSubtitle
            )

            if (uiState.isOwn) OwnProfileActions(obtainEvent = obtainEvent)

            ProfileStats(user = user, statistics = uiState.statistics)
        }

        GlassSegmentedControl(
            modifier = Modifier.fillMaxWidth(),
            options = listOf(
                stringResource(Res.string.profile_tab_photos),
                stringResource(Res.string.profile_tab_collections)
            ),
            selectedIndex = uiState.selectedTab.ordinal,
            onSelect = { index ->
                obtainEvent(UiEvent.SelectTab(Tab.entries[index]))
            }
        )
    }
}

/** Lines of the header column: the avatar, the name, the line under it and the bio. */
@Composable
private fun ProfileAbout(
    user: User,
    avatar: AvatarUi?,
    subtitle: String
) {
    val appColor = AppTheme.color
    val appSize = AppTheme.size
    val appTypography = AppTheme.typography

    avatar?.let {
        UserAvatar(
            avatar = it,
            size = appSize.avatar.profile
        )
    }

    Text(
        text = user.name,
        style = appTypography.h3.bold,
        color = appColor.text.title,
        textAlign = TextAlign.Center
    )

    Text(
        text = subtitle,
        style = appTypography.h7.medium,
        color = appColor.text.subtitle,
        textAlign = TextAlign.Center
    )

    user.bio?.let { bio ->
        Text(
            text = bio,
            style = appTypography.h6.regular,
            color = appColor.text.common,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun OwnProfileActions(obtainEvent: (UiEvent) -> Unit) {
    val appPadding = AppTheme.padding

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(appPadding.small)
    ) {
        GlassButton(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            text = stringResource(Res.string.profile_edit),
            icon = AppIcons.Edit,
            onClick = { obtainEvent(UiEvent.ShowEdit) }
        )

        GlassButton(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            text = stringResource(Res.string.profile_upload),
            style = GlassButtonStyle.Solid,
            icon = AppIcons.Upload,
            onClick = { obtainEvent(UiEvent.Upload) }
        )
    }
}

/** The tiles are one height whatever their labels take. */
@Composable
private fun ProfileStats(
    user: User,
    statistics: Statistics?
) {
    val appPadding = AppTheme.padding

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(appPadding.small)
    ) {
        GlassStat(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            value = user.totalPhotos.toLong().toCompactString(),
            label = stringResource(Res.string.profile_stat_photos)
        )

        GlassStat(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            value = user.totalCollections.toLong().toCompactString(),
            label = stringResource(Res.string.profile_stat_collections)
        )

        statistics?.let {
            GlassStat(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                value = it.downloads.total.toCompactString(),
                label = stringResource(Res.string.profile_stat_downloads)
            )
        }
    }
}