package org.kimoteru.wallify.feature.downloads.presentation.ui.utils

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.scroll.scrollIndicator
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.downloads_title
import org.kimoteru.wallify.feature.downloads.presentation.ui.DownloadsContract.UiEvent
import org.kimoteru.wallify.feature.downloads.presentation.ui.DownloadsContract.UiState

@Composable
internal fun DownloadsList(
    uiState: UiState,
    state: LazyListState,
    contentPadding: PaddingValues,
    obtainEvent: (UiEvent) -> Unit
) {
    val appSize = AppTheme.size
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .scrollIndicator(state = state, contentPadding = contentPadding),
        state = state,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(appPadding.mediumSpecial),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item(key = Res.string.downloads_title.key) {
            Text(
                modifier = Modifier.widthIn(max = appSize.panel.contentMaxWidth).fillMaxWidth(),
                text = stringResource(Res.string.downloads_title),
                style = appTypography.h2.bold,
                color = appColor.text.title
            )
        }

        items(items = uiState.downloads, key = { download -> download.id }) { download ->
            DownloadCard(
                modifier = Modifier
                    .animateItem()
                    .widthIn(max = appSize.panel.contentMaxWidth)
                    .fillMaxWidth(),
                download = download,
                canReveal = uiState.canReveal,
                obtainEvent = obtainEvent
            )
        }
    }
}