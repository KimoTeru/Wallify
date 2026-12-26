package org.kimoteru.wallify

import org.kimoteru.wallify.core.domain.repository.AuthRepository
import org.kimoteru.wallify.core.domain.repository.CollectionRepository
import org.kimoteru.wallify.core.domain.repository.ConnectivityRepository
import org.kimoteru.wallify.core.domain.repository.PhotoRepository
import org.kimoteru.wallify.core.domain.repository.RequestStatsRepository
import org.kimoteru.wallify.core.domain.repository.TopicRepository
import org.kimoteru.wallify.core.domain.repository.UserRepository
import org.kimoteru.wallify.core.testing.data.SampleData
import org.kimoteru.wallify.core.testing.fake.FakeAuthRepository
import org.kimoteru.wallify.core.testing.fake.FakeCollectionRepository
import org.kimoteru.wallify.core.testing.fake.FakeConnectivityRepository
import org.kimoteru.wallify.core.testing.fake.FakePhotoRepository
import org.kimoteru.wallify.core.testing.fake.FakeRequestStatsRepository
import org.kimoteru.wallify.core.testing.fake.FakeTopicRepository
import org.kimoteru.wallify.core.testing.fake.FakeUserRepository
import org.koin.core.context.loadKoinModules
import org.koin.dsl.module

/**
 * The app as it is, only with a signed-in user and the photos of [SamplePhotos] in place of the backend: the numbers
 * do not depend on the network, and a measurement spends nothing of the request limit.
 */
class BenchmarkApplication : MainApplication() {
    override fun onCreate() {
        super.onCreate()

        val photos = SamplePhotos(directory = cacheDir).photos

        loadKoinModules(
            module {
                single<AuthRepository> { FakeAuthRepository().apply { session.tryEmit(true) } }
                single<ConnectivityRepository> { FakeConnectivityRepository() }
                single<PhotoRepository> { FakePhotoRepository(photos) }
                single<TopicRepository> { FakeTopicRepository(photos = photos) }
                single<CollectionRepository> { FakeCollectionRepository(photos = photos) }
                single<UserRepository> { FakeUserRepository(currentUser = SampleData.currentUser) }
                single<RequestStatsRepository> { FakeRequestStatsRepository(SampleData.requestStats) }
            }
        )
    }
}