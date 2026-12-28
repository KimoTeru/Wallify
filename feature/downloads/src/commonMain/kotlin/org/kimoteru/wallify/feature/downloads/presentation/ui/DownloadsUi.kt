package org.kimoteru.wallify.feature.downloads.presentation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.FloatingBarScreen
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassIconButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLevel
import org.kimoteru.wallify.core.designsystem.ui.glass.rememberScreenPadding
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.designsystem.ui.layout.ContentMessageLayout
import org.kimoteru.wallify.core.designsystem.ui.top_bar.DefaultTopBar
import org.kimoteru.wallify.core.model.download.PhotoDownload
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_back
import org.kimoteru.wallify.core.resources.generated.resources.downloads_clear
import org.kimoteru.wallify.core.resources.generated.resources.downloads_empty
import org.kimoteru.wallify.core.resources.generated.resources.downloads_empty_description
import org.kimoteru.wallify.core.resources.generated.resources.downloads_title
import org.kimoteru.wallify.feature.downloads.presentation.components.DownloadsComponent
import org.kimoteru.wallify.feature.downloads.presentation.ui.DownloadsContract.UiEvent
import org.kimoteru.wallify.feature.downloads.presentation.ui.DownloadsContract.UiState
import org.kimoteru.wallify.feature.downloads.presentation.ui.utils.DownloadCard

object DownloadsContract {
    @Immutable
    data class UiState(
        val downloads: List<PhotoDownload> = emptyList(),
        /** The system can show a saved file in its folder. */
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
    val appPadding = AppTheme.padding
    val appSize = AppTheme.size

    val uiState = component.getUiState()
    val obtainEvent = component::obtainUiEvent
    val screenPadding = rememberScreenPadding()
    val listState = rememberLazyListState()

    FloatingBarScreen(
        modifier = modifier,
        scrolledPx = {
            if (listState.firstVisibleItemIndex > 0) Int.MAX_VALUE else listState.firstVisibleItemScrollOffset
        },
        isBarPinned = true,
        bar = {
            DefaultTopBar(
                paddingValues = screenPadding.startHeader,
                actionsLeft = {
                    GlassIconButton(
                        icon = AppIcons.Back,
                        contentDescription = stringResource(Res.string.common_back),
                        level = GlassLevel.Floating,
                        onClick = { component.obtainBaseEvent(BaseContract.UiEvent.NavigateBack) }
                    )
                },
                actionsRight = {
                    if (uiState.hasEnded) {
                        GlassIconButton(
                            icon = AppIcons.Delete,
                            contentDescription = stringResource(Res.string.downloads_clear),
                            level = GlassLevel.Floating,
                            onClick = { obtainEvent(UiEvent.RemoveEnded) }
                        )
                    }
                }
            )
        }
    ) { topPadding ->
        if (uiState.downloads.isEmpty()) {
            ContentMessageLayout(
                modifier = Modifier.fillMaxSize(),
                title = stringResource(Res.string.downloads_empty),
                description = stringResource(Res.string.downloads_empty_description)
            )
            return@FloatingBarScreen
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(
                start = screenPadding.start,
                top = topPadding,
                end = screenPadding.end,
                bottom = screenPadding.bottom
            ),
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
}

@Composable
private fun DownloadsTitle(modifier: Modifier = Modifier) {
    val appColor = AppTheme.color
    val appTypography = AppTheme.typography

    Text(
        modifier = modifier,
        text = stringResource(Res.string.downloads_title),
        style = appTypography.h2.bold,
        color = appColor.text.title
    )
}