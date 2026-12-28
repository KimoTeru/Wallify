package org.kimoteru.wallify.feature.profile.presentation.ui.utils

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.common.extensions.toCompactString
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberIsWideWindow
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.enteringBlock
import org.kimoteru.wallify.core.designsystem.ui.blur.GlassBackdrop
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassCard
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassChip
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassIconButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLevel
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassSegmentedControl
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassStat
import org.kimoteru.wallify.core.designsystem.ui.glass.rememberScreenPadding
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.designsystem.ui.image.ProgressiveAsyncImage
import org.kimoteru.wallify.core.designsystem.ui.layout.ErrorContentLayout
import org.kimoteru.wallify.core.designsystem.ui.shimmer.ShimmerBox
import org.kimoteru.wallify.core.model.stats.Statistics
import org.kimoteru.wallify.core.model.user.User
import org.kimoteru.wallify.core.presentation.photo.AvatarUi
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.PhotoFilterChips
import org.kimoteru.wallify.core.presentation.photo.UserAvatar
import org.kimoteru.wallify.core.presentation.photo.mosaicHeaderPadding
import org.kimoteru.wallify.core.presentation.photo.toDomain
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

/**
 * A photo of the author from edge to edge ([backdrop]) with the profile on a glass card over it, then the tab switch
 * and the filters of the photos. The own profile has its actions in the corner of the photo.
 */
@Composable
internal fun ProfileHeader(
    modifier: Modifier = Modifier,
    uiState: UiState,
    backdrop: PhotoCardUi?,
    obtainEvent: (UiEvent) -> Unit
) {
    val appPadding = AppTheme.padding
    val appSize = AppTheme.size

    val screenPadding = rememberScreenPadding()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .enteringBlock(),
        verticalArrangement = Arrangement.spacedBy(appPadding.mediumSpecial)
    ) {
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
                // As high as the buttons need and a bit more: the photo is seen over the card.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = screenPadding.headerEnd)
                        .height(appSize.avatar.profile),
                    horizontalArrangement = Arrangement.spacedBy(appPadding.small, Alignment.End)
                ) {
                    if (uiState.isOwn) OwnProfileActions(obtainEvent = obtainEvent)
                }

                ProfileCard(
                    modifier = Modifier
                        .padding(start = screenPadding.start, end = screenPadding.end)
                        .fillMaxWidth(),
                    uiState = uiState,
                    obtainEvent = obtainEvent
                )
            }
        }

        ProfileFilters(
            modifier = Modifier.mosaicHeaderPadding(screenPadding.full),
            uiState = uiState,
            obtainEvent = obtainEvent
        )
    }
}

/** Who it is and the counters; a wide window has them in one row. */
@Composable
private fun ProfileCard(
    modifier: Modifier = Modifier,
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    val appCorner = AppTheme.corner
    val appPadding = AppTheme.padding
    val appSize = AppTheme.size

    val user = uiState.user
    val isWide = rememberIsWideWindow()

    if (user == null && (uiState.error == null || uiState.isLoading)) {
        ShimmerBox(
            modifier = modifier.height(appSize.avatar.profile),
            shape = RoundedCornerShape(appCorner.panel)
        )
        return
    }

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

            isWide -> Row(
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

            else -> Column(verticalArrangement = Arrangement.spacedBy(appPadding.medium)) {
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
    }
}

@Composable
private fun ProfileFilters(
    modifier: Modifier = Modifier,
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    val appPadding = AppTheme.padding
    val appSize = AppTheme.size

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
            onSelect = { index ->
                obtainEvent(UiEvent.SelectTab(Tab.entries[index]))
            }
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

/** The avatar and beside it the name, the line under it and the bio. */
@Composable
private fun ProfileAbout(
    modifier: Modifier = Modifier,
    user: User,
    avatar: AvatarUi?,
    subtitle: String
) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appSize = AppTheme.size
    val appTypography = AppTheme.typography

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(appPadding.medium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        avatar?.let { UserAvatar(avatar = it, size = appSize.avatar.profile) }

        Column(
            modifier = Modifier.weight(1f),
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
}

@Composable
private fun OwnProfileActions(obtainEvent: (UiEvent) -> Unit) {
    GlassIconButton(
        icon = AppIcons.Edit,
        contentDescription = stringResource(Res.string.profile_edit),
        level = GlassLevel.Floating,
        onClick = { obtainEvent(UiEvent.ShowEdit) }
    )

    GlassIconButton(
        icon = AppIcons.Upload,
        contentDescription = stringResource(Res.string.profile_upload),
        level = GlassLevel.Floating,
        onClick = { obtainEvent(UiEvent.Upload) }
    )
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