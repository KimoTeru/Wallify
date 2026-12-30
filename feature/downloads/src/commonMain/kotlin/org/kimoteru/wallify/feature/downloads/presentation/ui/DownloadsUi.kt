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

/** The state and the events of the downloads screen. */
object DownloadsContract {
    /** What the downloads screen draws. */
    @Immutable
    data class UiState(
        /** The downloads, the last started first. */
        val downloads: List<PhotoDownload> = emptyList(),
        /** The system can show a saved file in its folder. */
        val canReveal: Boolean = false
    ) : BaseContract.UiState {

        /** At least one download is over, so there is something to clear from the list. */
        val hasEnded: Boolean
            get() = downloads.any { !it.isActive }
    }

    /** What the user does on the downloads screen. */
    sealed interface UiEvent : BaseContract.UiEvent {
        /** Opens the screen of the downloaded photo. */
        data class OpenPhoto(val photoId: String) : UiEvent

        /** Opens the saved file. */
        data class OpenFile(val id: String) : UiEvent

        /** Shows the saved file in its folder. */
        data class RevealFile(val id: String) : UiEvent

        /** Downloads a failed photo again. */
        data class Retry(val id: String) : UiEvent

        /** Stops a running download, an ended one only leaves the list. */
        data class Remove(val id: String) : UiEvent

        /** Clears everything that has ended from the list. */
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

/** The downloads screen: the photos the app is saving or has saved, and what can be done with each. */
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