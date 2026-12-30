package org.kimoteru.wallify.feature.downloads.data

import kotlinx.coroutines.flow.StateFlow
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.domain.repository.DownloadRepository
import org.kimoteru.wallify.core.model.download.PhotoDownload
import org.kimoteru.wallify.feature.downloads.domain.DownloadsScreenRepository
import org.koin.core.annotation.Factory

/** The downloads screen over the shared [DownloadRepository]: the downloads belong to the app, not to the screen. */
@Factory
internal class DownloadsScreenRepositoryImpl(
    private val downloadRepository: DownloadRepository
) : DownloadsScreenRepository {

    override val downloads: StateFlow<List<PhotoDownload>>
        get() = downloadRepository.downloads

    override val canReveal: Boolean
        get() = downloadRepository.canReveal

    override suspend fun open(id: String): Response<Unit> = downloadRepository.open(id)

    override suspend fun reveal(id: String): Response<Unit> = downloadRepository.reveal(id)

    override fun retry(id: String) = downloadRepository.retry(id)

    override fun remove(id: String) = downloadRepository.remove(id)

    override fun removeEnded() = downloadRepository.removeEnded()
}