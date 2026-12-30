package org.kimoteru.wallify.feature.profile.presentation.ui.utils

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.common.extensions.toCompactString
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberIsWideWindow
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassCard
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLevel
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassStat
import org.kimoteru.wallify.core.designsystem.ui.layout.ErrorContentLayout
import org.kimoteru.wallify.core.designsystem.ui.shimmer.ShimmerBox
import org.kimoteru.wallify.core.model.stats.Statistics
import org.kimoteru.wallify.core.model.user.User
import org.kimoteru.wallify.core.presentation.photo.AvatarUi
import org.kimoteru.wallify.core.presentation.photo.UserAvatar
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.profile_stat_collections
import org.kimoteru.wallify.core.resources.generated.resources.profile_stat_downloads
import org.kimoteru.wallify.core.resources.generated.resources.profile_stat_photos
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.UiEvent
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.UiState

/** The card of the profile: a shimmer while the user is loaded, then who it is and the counters. */
@Composable
internal fun ProfileCard(
    modifier: Modifier = Modifier,
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    val appSize = AppTheme.size
    val appCorner = AppTheme.corner

    val isWaiting = uiState.user == null && (uiState.error == null || uiState.isLoading)

    if (isWaiting) {
        ShimmerBox(
            modifier = modifier.height(appSize.avatar.profile),
            shape = RoundedCornerShape(appCorner.panel)
        )
    } else {
        ProfilePanel(modifier = modifier, uiState = uiState, obtainEvent = obtainEvent)
    }
}

/** The glass panel with the loaded user or the failure; a wide window has the parts in one row. */
@Composable
private fun ProfilePanel(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val appCorner = AppTheme.corner
    val appPadding = AppTheme.padding

    val user = uiState.user
    val isWide = rememberIsWideWindow()

    // Any photo may be under the card: on clear glass the small text is lost.
    GlassCard(
        modifier = modifier,
        level = GlassLevel.Panel,
        corners = appCorner.panel,
        paddingValues = PaddingValues(appPadding.medium)
    ) {
        when {
            // Without the user the profile has nothing to show: the failure takes its place.
            user == null -> ErrorContentLayout(
                error = uiState.error,
                onRetry = { obtainEvent(UiEvent.Retry) }
            )

            isWide -> WideProfile(user = user, uiState = uiState)

            else -> NarrowProfile(user = user, uiState = uiState)
        }
    }
}

/** Who it is beside the counters. */
@Composable
private fun WideProfile(user: User, uiState: UiState) {
    val appSize = AppTheme.size
    val appPadding = AppTheme.padding

    Row(
        horizontalArrangement = Arrangement.spacedBy(appPadding.large),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ProfileAbout(
            modifier = Modifier.weight(1f),
            user = user,
            avatar = uiState.avatar,
            subtitle = uiState.userSubtitle
        )

        ProfileStats(
            modifier = Modifier.width(appSize.panel.inspectorWidth),
            user = user,
            statistics = uiState.statistics
        )
    }
}

/** Who it is over the counters. */
@Composable
private fun NarrowProfile(user: User, uiState: UiState) {
    val appPadding = AppTheme.padding

    Column(verticalArrangement = Arrangement.spacedBy(appPadding.medium)) {
        ProfileAbout(
            modifier = Modifier.fillMaxWidth(),
            user = user,
            avatar = uiState.avatar,
            subtitle = uiState.userSubtitle
        )

        ProfileStats(
            modifier = Modifier.fillMaxWidth(),
            user = user,
            statistics = uiState.statistics
        )
    }
}

/** The avatar and beside it the name, the line under it and the bio. */
@Composable
private fun ProfileAbout(
    modifier: Modifier = Modifier,
    user: User,
    avatar: AvatarUi?,
    subtitle: String
) {
    val appSize = AppTheme.size
    val appPadding = AppTheme.padding

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(appPadding.medium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        avatar?.let { UserAvatar(avatar = it, size = appSize.avatar.profile) }

        ProfileTexts(
            modifier = Modifier.weight(1f),
            user = user,
            subtitle = subtitle
        )
    }
}

/** The name, the line under it and the bio. */
@Composable
private fun ProfileTexts(user: User, subtitle: String, modifier: Modifier = Modifier) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(appPadding.small)
    ) {
        Text(
            text = user.name,
            style = appTypography.h3.bold,
            color = appColor.text.title
        )

        Text(
            text = subtitle,
            style = appTypography.h7.medium,
            color = appColor.text.common
        )

        user.bio?.let { bio ->
            Text(
                text = bio,
                style = appTypography.h6.regular,
                color = appColor.text.common
            )
        }
    }
}

/** The tiles are one height whatever their labels take. */
@Composable
private fun ProfileStats(
    modifier: Modifier = Modifier,
    user: User,
    statistics: Statistics?
) {
    val appPadding = AppTheme.padding

    Row(
        modifier = modifier.height(IntrinsicSize.Max),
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