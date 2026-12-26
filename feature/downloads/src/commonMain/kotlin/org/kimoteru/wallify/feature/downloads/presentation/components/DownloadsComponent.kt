package org.kimoteru.wallify.feature.downloads.presentation.components

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.onError
import org.kimoteru.wallify.core.domain.repository.DownloadRepository
import org.kimoteru.wallify.core.model.download.PhotoDownload
import org.kimoteru.wallify.core.presentation.base.BaseComponent
import org.kimoteru.wallify.core.presentation.base.BaseLogic
import org.kimoteru.wallify.core.presentation.base.BaseNavigationEvent
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.NotifierManager
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.downloads_file_gone
import org.kimoteru.wallify.feature.downloads.presentation.ui.DownloadsContract.UiEvent
import org.kimoteru.wallify.feature.downloads.presentation.ui.DownloadsContract.UiState
import org.koin.core.annotation.Factory

interface DownloadsComponent : BaseComponent<UiState, UiEvent>

/** The list of the downloads. They belong to the app ([DownloadRepository]): the screen only shows and drives them. */
@Factory
class DownloadsLogic(
    private val downloadRepository: DownloadRepository,
    private val notifierManager: NotifierManager
) : BaseLogic<UiState, UiEvent, DownloadsNavigationEvent>() {

    override val uiState: StateFlow<UiState>
        field = MutableStateFlow(
            UiState(downloads = downloadRepository.downloads.value, canReveal = downloadRepository.canReveal)
        )

    override fun onCreate() {
        coroutineScope.launch {
            downloadRepository.downloads.collect { downloads -> updateDownloads(downloads) }
        }
    }

    override fun obtainUiEvent(event: UiEvent) {
        when (event) {
            is UiEvent.OpenPhoto -> navigate(DownloadsNavigationEvent.OpenPhoto(event.photoId))
            is UiEvent.OpenFile -> withFile { downloadRepository.open(event.id) }
            is UiEvent.RevealFile -> withFile { downloadRepository.reveal(event.id) }
            is UiEvent.Retry -> downloadRepository.retry(event.id)
            is UiEvent.Remove -> downloadRepository.remove(event.id)
            is UiEvent.RemoveEnded -> downloadRepository.removeEnded()
        }
    }

    /** A file that cannot be opened is almost always one the user has deleted; its line offers a repeat by itself. */
    private fun withFile(action: suspend () -> Response<Unit>) {
        coroutineScope.launch {
            action().onError { notifierManager.showShort(getString(Res.string.downloads_file_gone)) }
        }
    }

    private fun updateDownloads(downloads: List<PhotoDownload>) {
        uiState.update { it.copy(downloads = downloads) }
    }
}

sealed interface DownloadsNavigationEvent : BaseNavigationEvent {
    data class OpenPhoto(val photoId: String) : DownloadsNavigationEvent
}