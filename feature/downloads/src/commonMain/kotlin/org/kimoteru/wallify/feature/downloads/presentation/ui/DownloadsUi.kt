package org.kimoteru.wallify.feature.downloads.presentation.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.FloatingBarScreen
import org.kimoteru.wallify.core.designsystem.ui.glass.rememberScreenPadding
import org.kimoteru.wallify.core.designsystem.ui.glass.scrolledPx
import org.kimoteru.wallify.core.designsystem.ui.layout.ContentMessageLayout
import org.kimoteru.wallify.core.model.download.PhotoDownload
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.downloads_empty
import org.kimoteru.wallify.core.resources.generated.resources.downloads_empty_description
import org.kimoteru.wallify.feature.downloads.presentation.components.DownloadsComponent
import org.kimoteru.wallify.feature.downloads.presentation.ui.DownloadsContract.UiEvent
import org.kimoteru.wallify.feature.downloads.presentation.ui.DownloadsContract.UiState
import org.kimoteru.wallify.feature.downloads.presentation.ui.utils.DownloadsList
import org.kimoteru.wallify.feature.downloads.presentation.ui.utils.DownloadsTopBar

object DownloadsContract {
    @Immutable
    data class UiState(
        /** The last started first. */
        val downloads: List<PhotoDownload> = emptyList(),
        val canReveal: Boolean = false
    ) : BaseContract.UiState {

        val hasEnded: Boolean
            get() = downloads.any { !it.isActive }
    }

    sealed interface UiEvent : BaseContract.UiEvent {
        data class OpenPhoto(val photoId: String) : UiEvent

        data class OpenFile(val id: String) : UiEvent

        data class RevealFile(val id: String) : UiEvent

        data class Retry(val id: String) : UiEvent

        /** Stops a running download, an ended one only leaves the list. */
        data class Remove(val id: String) : UiEvent

        data object RemoveEnded : UiEvent
    }
}

@Preview
@Composable
fun PreviewDownloadsUi() {
    AppTheme {
        DownloadsUi(
            component = object : DownloadsComponent {
                @Composable
                override fun getUiState(): UiState = UiState()
            }
        )
    }
}

@Composable
fun DownloadsUi(
    modifier: Modifier = Modifier,
    component: DownloadsComponent
) {
    val uiState = component.getUiState()
    val obtainEvent = component::obtainUiEvent
    val screenPadding = rememberScreenPadding()
    val listState = rememberLazyListState()

    FloatingBarScreen(
        modifier = modifier,
        scrolledPx = { listState.scrolledPx() },
        isBarPinned = true,
        bar = {
            DownloadsTopBar(
                paddingValues = screenPadding.startHeader,
                isVisibleClear = uiState.hasEnded,
                onBackClick = { component.obtainBaseEvent(BaseContract.UiEvent.NavigateBack) },
                onClearClick = { obtainEvent(UiEvent.RemoveEnded) }
            )
        }
    ) { topPadding ->
        if (uiState.downloads.isEmpty()) {
            ContentMessageLayout(
                modifier = Modifier.fillMaxSize(),
                title = stringResource(Res.string.downloads_empty),
                description = stringResource(Res.string.downloads_empty_description)
            )
        } else {
            DownloadsList(
                uiState = uiState,
                state = listState,
                contentPadding = PaddingValues(
                    start = screenPadding.start,
                    top = topPadding,
                    end = screenPadding.end,
                    bottom = screenPadding.bottom
                ),
                obtainEvent = obtainEvent
            )
        }
    }
}