package org.kimoteru.wallify.feature.downloads.presentation.ui.utils

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.downloads_title
import org.kimoteru.wallify.feature.downloads.presentation.ui.DownloadsContract.UiEvent
import org.kimoteru.wallify.feature.downloads.presentation.ui.DownloadsContract.UiState

/** The title of the screen and a card for every download. */
@Composable
internal fun DownloadsList(
    uiState: UiState,
    state: LazyListState,
    contentPadding: PaddingValues,
    obtainEvent: (UiEvent) -> Unit
) {
    val appSize = AppTheme.size
    val appPadding = AppTheme.padding

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = state,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(appPadding.mediumSpecial),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item(key = Res.string.downloads_title.key) {
            DownloadsTitle(modifier = Modifier.widthIn(max = appSize.panel.contentMaxWidth).fillMaxWidth())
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