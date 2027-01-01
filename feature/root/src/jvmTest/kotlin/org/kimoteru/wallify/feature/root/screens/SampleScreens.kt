package org.kimoteru.wallify.feature.root.screens

import androidx.compose.runtime.Composable
import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.model.download.DownloadStatus
import org.kimoteru.wallify.core.model.download.PhotoDownload
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.stats.EndpointStat
import org.kimoteru.wallify.core.model.stats.RateLimit
import org.kimoteru.wallify.core.model.stats.StatSeries
import org.kimoteru.wallify.core.model.stats.Statistics
import org.kimoteru.wallify.core.model.topic.Topic
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.core.presentation.photo.AvatarUi
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.UserCardUi
import org.kimoteru.wallify.core.presentation.photo.toAvatarUi
import org.kimoteru.wallify.core.presentation.topic.TopicCardUi
import org.kimoteru.wallify.feature.auth.presentation.components.AuthComponent
import org.kimoteru.wallify.feature.auth.presentation.ui.AuthContract
import org.kimoteru.wallify.feature.auth.presentation.ui.AuthUi
import org.kimoteru.wallify.feature.collections.presentation.components.CollectionComponent
import org.kimoteru.wallify.feature.collections.presentation.components.CollectionsComponent
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionForm
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionUi
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionsContract
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionsUi
import org.kimoteru.wallify.feature.downloads.presentation.components.DownloadsComponent
import org.kimoteru.wallify.feature.downloads.presentation.ui.DownloadsContract
import org.kimoteru.wallify.feature.downloads.presentation.ui.DownloadsUi
import org.kimoteru.wallify.feature.feed.presentation.components.FeedComponent
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedUi
import org.kimoteru.wallify.feature.photo.presentation.components.PhotoComponent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoUi
import org.kimoteru.wallify.feature.profile.presentation.components.ProfileComponent
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileUi
import org.kimoteru.wallify.feature.random.presentation.components.RandomComponent
import org.kimoteru.wallify.feature.random.presentation.ui.RandomContract
import org.kimoteru.wallify.feature.random.presentation.ui.RandomUi
import org.kimoteru.wallify.feature.settings.presentation.components.SettingsComponent
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsContract
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsUi
import org.kimoteru.wallify.feature.splash.presentation.components.SplashComponent
import org.kimoteru.wallify.feature.splash.presentation.ui.SplashContract
import org.kimoteru.wallify.feature.splash.presentation.ui.SplashUi
import org.kimoteru.wallify.feature.topics.presentation.components.TopicsComponent
import org.kimoteru.wallify.feature.topics.presentation.ui.TopicsContract
import org.kimoteru.wallify.feature.topics.presentation.ui.TopicsUi

/**
 * The screens with everything on them that they can show: the longest names, all the blocks, no loading. A test of
 * another state passes its own lists or state.
 */
internal object SampleScreens {

    const val LONG_NAME = "Jane Example of the Very Long Family Name"

    private val SingleCard = listOf(card("p1", LONG_NAME))

    /** More than one row in any window, like the backend has. */
    private val ManyTopics = Array(20) { index ->
        topicCard("topic-$index", if (index == 0) LONG_NAME else "Topic $index")
    }

    private val ManyCollections = Array(20) { index ->
        collectionCard("$index", if (index == 0) LONG_NAME else "Collection $index")
    }

    @Composable
    fun Splash() = SplashUi(
        component = object : SplashComponent {
            @Composable
            override fun getUiState() = SplashContract.UiState()
        }
    )

    @Composable
    fun Auth() = AuthUi(
        component = object : AuthComponent {
            @Composable
            override fun getUiState() = AuthContract.UiState(isSigningIn = true)
        }
    )

    @Composable
    fun Feed(
        isFiltersVisible: Boolean = false,
        isTopicsExpanded: Boolean = false,
        cards: List<PhotoCardUi> = listOf(card("p1", LONG_NAME), card("p2", "Lee")),
        photoFlow: Flow<PagingData<PhotoCardUi>> = loaded(*cards.toTypedArray()),
        topicFlow: Flow<PagingData<TopicCardUi>> = loaded(*ManyTopics),
        showcaseFlow: Flow<PagingData<CollectionCardUi>> = loaded(*ManyCollections)
    ) = FeedUi(
        component = object : FeedComponent {
            override val canNavigateBack = false
            override val photos = photoFlow
            override val collections = loaded<CollectionCardUi>()
            override val users = loaded<UserCardUi>()
            override val topics = topicFlow
            override val showcase = showcaseFlow

            @Composable
            override fun getUiState() = FeedContract.UiState(
                isVisibleFilters = isFiltersVisible,
                isTopicsExpanded = isTopicsExpanded
            )
        }
    )

    @Composable
    fun Topics(
        cards: List<PhotoCardUi> = SingleCard,
        topicFlow: Flow<PagingData<Topic>> = loaded(
            Topic("t1", "nature", "Nature and its patterns", null, 1, coverPhoto = null, isIllustration = false)
        ),
        photoFlow: Flow<PagingData<PhotoCardUi>> = loaded(*cards.toTypedArray())
    ) = TopicsUi(
        component = object : TopicsComponent {
            override val topics = topicFlow
            override val photos = photoFlow

            @Composable
            override fun getUiState() = TopicsContract.UiState(selectedSlug = "nature")
        }
    )

    @Composable
    fun Random(
        cards: List<PhotoCardUi> = SingleCard,
        state: RandomContract.UiState = RandomContract.UiState(photos = cards)
    ) = RandomUi(
        component = object : RandomComponent {
            @Composable
            override fun getUiState() = state
        }
    )

    @Composable
    fun Photo(
        wallpaper: PhotoContract.WallpaperUi? = null,
        state: PhotoContract.UiState = photoState(wallpaper)
    ) = PhotoUi(
        component = object : PhotoComponent {
            override val collections = loaded(collection("1", LONG_NAME), collection("2", "Sky"))

            @Composable
            override fun getUiState() = state
        }
    )

    @Composable
    fun Collections(
        form: CollectionForm? = null,
        cards: List<CollectionCardUi> = listOf(collectionCard("1", LONG_NAME), collectionCard("2", "Sky")),
        collectionFlow: Flow<PagingData<CollectionCardUi>> = loaded(*cards.toTypedArray())
    ) = CollectionsUi(
        component = object : CollectionsComponent {
            override val collections = collectionFlow

            @Composable
            override fun getUiState() = CollectionsContract.UiState(form = form)
        }
    )

    @Composable
    fun Collection(
        isDeleteVisible: Boolean = false,
        cards: List<PhotoCardUi> = SingleCard,
        photoFlow: Flow<PagingData<PhotoCardUi>> = loaded(*cards.toTypedArray()),
        state: CollectionContract.UiState = collectionState(isDeleteVisible)
    ) = CollectionUi(
        component = object : CollectionComponent {
            override val photos = photoFlow

            @Composable
            override fun getUiState() = state
        }
    )

    @Composable
    fun Profile(
        editForm: ProfileContract.EditForm? = null,
        cards: List<PhotoCardUi> = listOf(card("p1", "Kim")),
        photoFlow: Flow<PagingData<PhotoCardUi>> = loaded(*cards.toTypedArray()),
        state: ProfileContract.UiState = profileState(editForm)
    ) = ProfileUi(
        component = object : ProfileComponent {
            override val canNavigateBack = false
            override val photos = photoFlow
            override val collections = loaded<CollectionCardUi>()

            @Composable
            override fun getUiState() = state
        }
    )

    @Composable
    fun Downloads(downloads: List<PhotoDownload> = sampleDownloads()) = DownloadsUi(
        component = object : DownloadsComponent {
            @Composable
            override fun getUiState() = DownloadsContract.UiState(downloads = downloads, canReveal = true)
        }
    )

    @Composable
    fun Settings() = SettingsUi(
        component = object : SettingsComponent {
            @Composable
            override fun getUiState() = SettingsContract.UiState(
                account = SettingsContract.Account(LONG_NAME, "jane@example.com", AvatarUi("Jane", "J")),
                requestTotal = 1_234,
                canResetRequestStats = true,
                topEndpoints = listOf(EndpointStat("GET /collections/{id}/photos", count = 1_000)),
                rateLimit = RateLimit(limit = 50, remaining = 12, isEstimated = true),
                requestDays = List(30) { 4L },
                requestDaysTotal = 120,
                requestDaysMax = 4
            )
        }
    )

    private fun photoState(wallpaper: PhotoContract.WallpaperUi?) = PhotoContract.UiState(
        photo = photo(),
        image = PhotoContract.PhotoImageUi("p1", "", "", "", "", colorArgb = 0xFF336699L, aspectRatio = 1.5f),
        author = AvatarUi(name = LONG_NAME, initials = "J"),
        wallpaper = wallpaper,
        isLoading = false
    )

    private fun collectionState(isDeleteVisible: Boolean) = CollectionContract.UiState(
        collection = collection("1", LONG_NAME).copy(description = LONG_NAME, isPrivate = true, user = user()),
        author = AvatarUi(name = LONG_NAME, initials = "J"),
        currentUserId = user().id,
        isLoading = false,
        isVisibleDelete = isDeleteVisible
    )

    private fun profileState(editForm: ProfileContract.EditForm?) = ProfileContract.UiState(
        user = user(),
        avatar = user().toAvatarUi(imageUrl = null),
        userSubtitle = "@jane • Oslo",
        statistics = Statistics(
            downloads = StatSeries(total = 1_234_567, change = 0, values = emptyList()),
            views = StatSeries(total = 1, change = 0, values = emptyList())
        ),
        isLoading = false,
        isOwn = true,
        editForm = editForm
    )

    /** A download in each way it can go, so every look of a row is seen. */
    private fun sampleDownloads(): List<PhotoDownload> = listOf(
        download(DownloadStatus.Waiting),
        download(DownloadStatus.Running),
        download(DownloadStatus.Done),
        download(DownloadStatus.Failed)
    )

    private fun download(status: DownloadStatus) = PhotoDownload(
        id = status.name,
        photoId = "p1",
        author = LONG_NAME,
        previewUrl = "",
        quality = ImageQuality.High,
        status = status,
        receivedBytes = 2_000_000,
        totalBytes = 8_000_000
    )
}