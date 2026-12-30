package org.kimoteru.wallify.feature.collections.presentation.ui.utils

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.click.debouncedClickable
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassSegmentedControl
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.presentation.photo.AvatarUi
import org.kimoteru.wallify.core.presentation.photo.PhotoFilterChips
import org.kimoteru.wallify.core.presentation.photo.UserAvatar
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.collection_private
import org.kimoteru.wallify.core.resources.generated.resources.collection_tab_related
import org.kimoteru.wallify.core.resources.generated.resources.profile_collection_photos
import org.kimoteru.wallify.core.resources.generated.resources.profile_tab_photos
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.Tab
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.UiEvent
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.UiState

/** The author, the description, the number of photos and the choice of what the grid shows. */
@Composable
internal fun CollectionHeader(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    val appPadding = AppTheme.padding

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(appPadding.medium)
    ) {
        uiState.collection?.let { collection ->
            CollectionFacts(collection = collection, author = uiState.author, obtainEvent = obtainEvent)
            CollectionDescription(collection.description)
        }

        CollectionTabs(selectedTab = uiState.selectedTab, obtainEvent = obtainEvent)

        if (uiState.selectedTab == Tab.Photos) {
            PhotoFilterChips(
                modifier = Modifier.fillMaxWidth(),
                isCentered = true,
                orientations = uiState.orientations,
                selectedOrientation = uiState.orientation,
                onOrientationClick = { orientation -> obtainEvent(UiEvent.ToggleOrientation(orientation)) }
            )
        }
    }
}

/** The author, the number of photos and the mark of a private collection. */
@Composable
private fun CollectionFacts(collection: PhotoCollection, author: AvatarUi?, obtainEvent: (UiEvent) -> Unit) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(appPadding.medium),
        verticalArrangement = Arrangement.spacedBy(appPadding.small),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        author?.let { avatar -> CollectionAuthor(author = avatar, onClick = { obtainEvent(UiEvent.OpenAuthor) }) }

        Text(
            text = stringResource(Res.string.profile_collection_photos, collection.totalPhotos),
            style = appTypography.h7.medium,
            color = appColor.text.subtitle
        )

        if (collection.isPrivate) {
            Text(
                text = stringResource(Res.string.collection_private),
                style = appTypography.h7.medium,
                color = appColor.text.subtitle
            )
        }
    }
}

/** The avatar and the name of the author, which open their profile. */
@Composable
private fun CollectionAuthor(author: AvatarUi, onClick: () -> Unit) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .debouncedClickable(role = Role.Button, onClick = onClick)
            .padding(end = appPadding.mediumSpecial),
        horizontalArrangement = Arrangement.spacedBy(appPadding.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        UserAvatar(avatar = author)

        Text(
            text = author.name,
            style = appTypography.h6.semiBold,
            color = appColor.text.title
        )
    }
}

/** The text of the author about the collection, when there is one. */
@Composable
private fun CollectionDescription(description: String?) {
    val appSize = AppTheme.size
    val appColor = AppTheme.color
    val appTypography = AppTheme.typography

    description?.let { text ->
        Text(
            modifier = Modifier.widthIn(max = appSize.panel.contentMaxWidth),
            text = text,
            style = appTypography.h6.regular,
            color = appColor.text.common
        )
    }
}

/** The choice between the photos and the similar collections. */
@Composable
private fun ColumnScope.CollectionTabs(selectedTab: Tab, obtainEvent: (UiEvent) -> Unit) {
    val appSize = AppTheme.size

    GlassSegmentedControl(
        modifier = Modifier
            .align(Alignment.CenterHorizontally)
            .widthIn(max = appSize.panel.contentMaxWidth)
            .fillMaxWidth(),
        options = listOf(
            stringResource(Res.string.profile_tab_photos),
            stringResource(Res.string.collection_tab_related)
        ),
        selectedIndex = selectedTab.ordinal,
        onSelect = { index -> obtainEvent(UiEvent.SelectTab(Tab.entries[index])) }
    )
}