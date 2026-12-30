package org.kimoteru.wallify.core.data.session

import kotlinx.coroutines.CancellationException
import org.kimoteru.wallify.core.data.cache.CacheDatabaseCleaner
import org.kimoteru.wallify.core.data.download.FileDownloader
import org.kimoteru.wallify.core.domain.repository.DownloadRepository
import org.kimoteru.wallify.core.domain.repository.RequestStatsRepository
import org.kimoteru.wallify.core.domain.repository.UserRepository
import org.kimoteru.wallify.core.platform.managers.image.ImageCacheManager
import org.koin.core.annotation.Factory

/**
 * Every place where the app saves something about the user: the tables of the database (photos, users, collections,
 * topics, statistics, lists), the files in the cache, the list of the downloads (the photos saved to the folder of the
 * user are the user's and stay), the signed-in user, the request counters and the cached images (memory and disk of
 * the image loader). The settings of the app (theme, layouts, language) are not user data.
 */
@Factory
class SavedUserData(
    private val databaseCleaner: CacheDatabaseCleaner,
    private val fileDownloader: FileDownloader,
    private val downloadRepository: DownloadRepository,
    private val userRepository: UserRepository,
    private val requestStatsRepository: RequestStatsRepository,
    private val imageCacheManager: ImageCacheManager
) {

    /** Drops what was not loaded for a long time ([CacheDatabaseCleaner.pruneStale]). */
    suspend fun pruneStale() = attempt { databaseCleaner.pruneStale() }

    /** Erases everything. */
    suspend fun wipe() {
        userRepository.clearCurrentUser()
        attempt { databaseCleaner.clearAll() }
        attempt { downloadRepository.clear() }
        attempt { fileDownloader.clear() }
        attempt { imageCacheManager.clear() }
        requestStatsRepository.reset()
    }

    /** One failing step (a locked file) must not leave the other places with the old user's data. */
    private suspend fun attempt(block: suspend () -> Unit) {
        try {
            block()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            // The next sign-out or start without a session wipes it again.
        }
    }
}