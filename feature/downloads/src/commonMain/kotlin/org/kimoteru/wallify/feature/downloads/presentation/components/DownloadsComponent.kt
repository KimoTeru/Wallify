package org.kimoteru.wallify.feature.downloads.presentation.components

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.onError
import org.kimoteru.wallify.core.model.download.PhotoDownload
import org.kimoteru.wallify.core.presentation.base.BaseComponent
import org.kimoteru.wallify.core.presentation.base.BaseLogic
import org.kimoteru.wallify.core.presentation.base.BaseNavigationEvent
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.NotifierManager
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.downloads_file_gone
import org.kimoteru.wallify.feature.downloads.domain.DownloadsScreenRepository
import org.kimoteru.wallify.feature.downloads.presentation.ui.DownloadsContract.UiEvent
import org.kimoteru.wallify.feature.downloads.presentation.ui.DownloadsContract.UiState
import org.koin.core.annotation.Factory

/** What the downloads screen asks of its component: the state to draw and a way to send events. */
interface DownloadsComponent : BaseComponent<UiState, UiEvent>

/** The list of the downloads. They belong to the app: the screen only shows and drives them. */
@Factory
class DownloadsLogic(
    private val repository: DownloadsScreenRepository,
    private val notifierManager: NotifierManager
) : BaseLogic<UiState, UiEvent, DownloadsNavigationEvent>() {

    override val uiState: StateFlow<UiState>
        field = MutableStateFlow(UiState(downloads = repository.downloads.value, canReveal = repository.canReveal))

    override fun onCreate() {
        coroutineScope.launch {
            repository.downloads.collect { downloads -> updateDownloads(downloads) }
        }
    }

    override fun obtainUiEvent(event: UiEvent) {
        when (event) {
            is UiEvent.OpenPhoto -> navigate(DownloadsNavigationEvent.OpenPhoto(event.photoId))
            is UiEvent.OpenFile -> runFileAction { repository.open(event.id) }
            is UiEvent.RevealFile -> runFileAction { repository.reveal(event.id) }
            is UiEvent.Retry -> repository.retry(event.id)
            is UiEvent.Remove -> repository.remove(event.id)
            is UiEvent.RemoveEnded -> repository.removeEnded()
        }
    }

    /** A file that cannot be opened is almost always one the user has deleted; its line offers a repeat by itself. */
    private fun runFileAction(action: suspend () -> Response<Unit>) {
        coroutineScope.launch {
            action().onError { notifierManager.showShort(getString(Res.string.downloads_file_gone)) }
        }
    }

    /** Keeps the list on screen in step with the downloads of the app. */
    private fun updateDownloads(downloads: List<PhotoDownload>) {
        uiState.update { it.copy(downloads = downloads) }
    }
}

/** Where the downloads screen asks its component to go. */
sealed interface DownloadsNavigationEvent : BaseNavigationEvent {
    /** To the screen of the photo that was downloaded. */
    data class OpenPhoto(val photoId: String) : DownloadsNavigationEvent
}