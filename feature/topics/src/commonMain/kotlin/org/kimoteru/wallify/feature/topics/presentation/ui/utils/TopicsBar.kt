package org.kimoteru.wallify.feature.topics.presentation.ui.utils

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.paging.compose.LazyPagingItems
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberIsShortWindow
import org.kimoteru.wallify.core.designsystem.ui.glass.ScreenPadding
import org.kimoteru.wallify.core.designsystem.ui.top_bar.DefaultTopBar
import org.kimoteru.wallify.core.model.topic.Topic
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.nav_topics
import org.kimoteru.wallify.feature.topics.presentation.ui.TopicsContract.UiEvent

/** The title and the chips of the topics: one under the other, or in one row when the window is short. */
@Composable
internal fun TopicsBar(
    topics: LazyPagingItems<Topic>,
    selectedSlug: String?,
    screenPadding: ScreenPadding,
    obtainEvent: (UiEvent) -> Unit
) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    if (rememberIsShortWindow()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(screenPadding.startHeader),
            horizontalArrangement = Arrangement.spacedBy(appPadding.small),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(Res.string.nav_topics),
                style = appTypography.h5.semiBold,
                color = appColor.text.title,
                maxLines = 1
            )

            TopicChips(
                modifier = Modifier.weight(1f),
                topics = topics,
                selectedSlug = selectedSlug,
                obtainEvent = obtainEvent
            )
        }
    } else {
        Column {
            DefaultTopBar(
                title = stringResource(Res.string.nav_topics),
                titleStyle = appTypography.h2.bold,
                paddingValues = screenPadding.startHeader
            )

            TopicChips(
                modifier = Modifier.padding(top = appPadding.small),
                topics = topics,
                selectedSlug = selectedSlug,
                contentPadding = PaddingValues(start = screenPadding.start, end = screenPadding.end),
                obtainEvent = obtainEvent
            )
        }
    }
}