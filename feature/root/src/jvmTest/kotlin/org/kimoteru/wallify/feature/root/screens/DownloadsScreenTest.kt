package org.kimoteru.wallify.feature.root.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import kotlin.test.Test
import org.kimoteru.wallify.core.model.download.DownloadStatus
import org.kimoteru.wallify.core.model.download.PhotoDownload
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.feature.downloads.presentation.components.DownloadsComponent
import org.kimoteru.wallify.feature.downloads.presentation.ui.DownloadsContract.UiEvent
import org.kimoteru.wallify.feature.downloads.presentation.ui.DownloadsContract.UiState
import org.kimoteru.wallify.feature.downloads.presentation.ui.DownloadsUi

@OptIn(ExperimentalTestApi::class)
class DownloadsScreenTest {

    private val events = RecordedEvents()

    @Test
    fun everyDownloadTellsHowItGoes() = screenTest(
        screen = {
            Downloads(
                download(DownloadStatus.Waiting),
                download(DownloadStatus.Failed),
                download(DownloadStatus.Running, totalBytes = 8_000_000),
                download(DownloadStatus.Running),
                download(DownloadStatus.Done, receivedBytes = 3_000_000)
            )
        }
    ) {
        listOf("In the queue", "Not downloaded", "2.0 of 8.0 MB", "2.0 MB", "3.0 MB").forEach { state ->
            onNodeWithText("High • $state").assertIsDisplayed()
        }
    }

    @Test
    fun savedFileIsOpenedShownAndForgotten() = screenTest(screen = { Downloads(download(DownloadStatus.Done)) }) {
        press("Show in folder")
        press("Remove from the list")
        press("Clear the list")

        events.assertNext(UiEvent.RevealFile("Done0"), UiEvent.Remove("Done0"), UiEvent.RemoveEnded)
    }

    @Test
    fun failedDownloadIsRepeatedAndTheRunningOneStopped() = screenTest(
        screen = { Downloads(download(DownloadStatus.Failed), download(DownloadStatus.Running)) }
    ) {
        press("Try again")
        press("Cancel the download")

        events.assertNext(UiEvent.Retry("Failed0"), UiEvent.Remove("Running0"))
    }

    @Test
    fun emptyListSaysHowToFillItAndIsLeft() = screenTest(screen = { Downloads() }) {
        onNodeWithText("Nothing downloaded yet").assertIsDisplayed()

        press("Back")

        events.assertNext(BaseContract.UiEvent.NavigateBack)
    }

    private fun download(status: DownloadStatus, receivedBytes: Long = 2_000_000, totalBytes: Long? = null) =
        PhotoDownload(
            id = "$status${totalBytes ?: 0}",
            photoId = "p1",
            author = "Jane Example",
            previewUrl = "",
            quality = ImageQuality.High,
            status = status,
            receivedBytes = receivedBytes,
            totalBytes = totalBytes
        )

    @Composable
    private fun Downloads(vararg downloads: PhotoDownload) = DownloadsUi(
        component = object : DownloadsComponent {
            @Composable
            override fun getUiState() = UiState(downloads = downloads.toList(), canReveal = true)

            override fun obtainUiEvent(event: UiEvent) = events.add(event)

            override fun obtainBaseEvent(baseEvent: BaseContract.UiEvent) = events.add(baseEvent)
        }
    )
}