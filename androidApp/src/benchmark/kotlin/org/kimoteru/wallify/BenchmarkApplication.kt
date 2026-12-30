package org.kimoteru.wallify

import org.kimoteru.wallify.core.domain.repository.AuthRepository
import org.kimoteru.wallify.core.domain.repository.CollectionRepository
import org.kimoteru.wallify.core.domain.repository.ConnectivityRepository
import org.kimoteru.wallify.core.domain.repository.DownloadRepository
import org.kimoteru.wallify.core.domain.repository.PhotoRepository
import org.kimoteru.wallify.core.domain.repository.RequestStatsRepository
import org.kimoteru.wallify.core.domain.repository.SearchRepository
import org.kimoteru.wallify.core.domain.repository.TopicRepository
import org.kimoteru.wallify.core.domain.repository.UserRepository
import org.kimoteru.wallify.core.domain.repository.WallpaperRepository
import org.kimoteru.wallify.core.testing.fake.FakeAuthRepository
import org.kimoteru.wallify.core.testing.fake.FakeCollectionRepository
import org.kimoteru.wallify.core.testing.fake.FakeConnectivityRepository
import org.kimoteru.wallify.core.testing.fake.FakeDownloadRepository
import org.kimoteru.wallify.core.testing.fake.FakePhotoRepository
import org.kimoteru.wallify.core.testing.fake.FakeRequestStatsRepository
import org.kimoteru.wallify.core.testing.fake.FakeSearchRepository
import org.kimoteru.wallify.core.testing.fake.FakeTopicRepository
import org.kimoteru.wallify.core.testing.fake.FakeUserRepository
import org.kimoteru.wallify.core.testing.fake.FakeWallpaperRepository
import org.koin.core.context.loadKoinModules
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * The app as it is, only with a signed-in user and [DemoData] in place of the backend: the numbers do not depend on the
 * network, and a measurement spends nothing of the request limit.
 */
class BenchmarkApplication : MainApplication() {
    override fun onCreate() {
        super.onCreate()

        val data = DemoData(DemoPictures(directory = cacheDir))

        loadKoinModules(
            module {
                backendFakes(data)
                deviceFakes(data)
            }
        )
    }

    /** The repositories that would answer from the backend, with the signed-in user's session. */
    private fun Module.backendFakes(data: DemoData) {
        val collections = FakeCollectionRepository(collections = data.collections, photos = data.photos)

        single<AuthRepository> { FakeAuthRepository().apply { session.tryEmit(true) } }
        single<PhotoRepository> { FakePhotoRepository(data.photos) }
        single<TopicRepository> { FakeTopicRepository(topics = data.topics, photos = data.photos) }
        single<CollectionRepository> { collections }
        single<UserRepository> {
            FakeUserRepository(
                currentUser = data.currentUser,
                users = data.users,
                savedPhotos = data.photos,
                savedCollections = collections.all,
                statistics = data.statistics
            )
        }
        single<SearchRepository> { FakeSearchRepository(data.photos, data.collections, data.users) }
    }

    /** The repositories of the device: tests press their buttons too, so nothing reaches the gallery or wallpaper. */
    private fun Module.deviceFakes(data: DemoData) {
        single<ConnectivityRepository> { FakeConnectivityRepository() }
        single<DownloadRepository> { FakeDownloadRepository(data.downloads, canReveal = false) }
        single<WallpaperRepository> { FakeWallpaperRepository() }
        single<RequestStatsRepository> { FakeRequestStatsRepository(data.requestStats).apply { days = data.days } }
    }
}