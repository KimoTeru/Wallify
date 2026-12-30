package org.kimoteru.wallify.feature.downloads.presentation.components

import kotlinx.coroutines.flow.StateFlow
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.download.PhotoDownload
import org.kimoteru.wallify.core.testing.fake.FakeDownloadRepository
import org.kimoteru.wallify.feature.downloads.domain.DownloadsScreenRepository

class FakeDownloadsScreenRepository(private val shared: FakeDownloadRepository) : DownloadsScreenRepository {

    override val downloads: StateFlow<List<PhotoDownload>>
        get() = shared.downloads

    override val canReveal: Boolean
        get() = shared.canReveal

    override suspend fun open(id: String): Response<Unit> = shared.open(id)

    override suspend fun reveal(id: String): Response<Unit> = shared.reveal(id)

    override fun retry(id: String) = shared.retry(id)

    override fun remove(id: String) = shared.remove(id)

    override fun removeEnded() = shared.removeEnded()
}