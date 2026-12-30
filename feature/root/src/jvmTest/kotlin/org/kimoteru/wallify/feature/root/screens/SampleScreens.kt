package org.kimoteru.wallify.feature.root.screens

import androidx.compose.runtime.Composable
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
import org.kimoteru.wallify.feature.topics.presentation.components.TopicsComponent
import org.kimoteru.wallify.feature.topics.presentation.ui.TopicsContract
import org.kimoteru.wallify.feature.topics.presentation.ui.TopicsUi

/** The screens with everything on them that they can show: the longest names, all the blocks, no loading. */
internal object SampleScreens {

    const val LONG_NAME = "Jane Example of the Very Long Family Name"

    private val SingleCard = listOf(card("p1", LONG_NAME))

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
        cards: List<PhotoCardUi> = listOf(card("p1", LONG_NAME), card("p2", "Lee"))
    ) = FeedUi(
        component = object : FeedComponent {
            override val canNavigateBack = false
            override val photos = loaded(*cards.toTypedArray())
            override val collections = loaded<CollectionCardUi>()
            override val users = loaded<UserCardUi>()
            override val topics = loaded(topicCard("nature", LONG_NAME), topicCard("travel", "Travel"))
            override val showcase = loaded(collectionCard("7", LONG_NAME), collectionCard("8", "Sky"))

            @Composable
            override fun getUiState() = FeedContract.UiState(isFiltersVisible = isFiltersVisible)
        }
    )

    @Composable
    fun Topics(cards: List<PhotoCardUi> = SingleCard) = TopicsUi(
        component = object : TopicsComponent {
            override val topics = loaded(
                Topic("t1", "nature", "Nature and its patterns", null, 1, coverPhoto = null, isIllustration = false)
            )
            override val photos = loaded(*cards.toTypedArray())

            @Composable
            override fun getUiState() = TopicsContract.UiState(selectedSlug = "nature")
        }
    )

    @Composable
    fun Random(cards: List<PhotoCardUi> = SingleCard) = RandomUi(
        component = object : RandomComponent {
            @Composable
            override fun getUiState() = RandomContract.UiState(photos = cards)
        }
    )

    @Composable
    fun Photo(wallpaper: PhotoContract.WallpaperUi? = null) = PhotoUi(
        component = object : PhotoComponent {
            override val collections = loaded(collection("1", LONG_NAME), collection("2", "Sky"))

            @Composable
            override fun getUiState() = PhotoContract.UiState(
                photo = photo(),
                image = PhotoContract.PhotoImageUi("p1", "", "", "", "", colorArgb = 0xFF336699L, aspectRatio = 1.5f),
                author = AvatarUi(name = LONG_NAME, initials = "J", imageUrl = null),
                wallpaper = wallpaper,
                isLoading = false
            )
        }
    )

    @Composable
    fun Collections(
        form: CollectionForm? = null,
        cards: List<CollectionCardUi> = listOf(collectionCard("1", LONG_NAME), collectionCard("2", "Sky"))
    ) = CollectionsUi(
        component = object : CollectionsComponent {
            override val collections = loaded(*cards.toTypedArray())

            @Composable
            override fun getUiState() = CollectionsContract.UiState(form = form)
        }
    )

    @Composable
    fun Collection(
        isDeleteVisible: Boolean = false,
        cards: List<PhotoCardUi> = SingleCard
    ) = CollectionUi(
        component = object : CollectionComponent {
            override val photos = loaded(*cards.toTypedArray())

            @Composable
            override fun getUiState() = CollectionContract.UiState(
                collection = collection("1", LONG_NAME).copy(description = LONG_NAME, isPrivate = true, user = user()),
                author = AvatarUi(name = LONG_NAME, initials = "J", imageUrl = null),
                currentUserId = user().id,
                isLoading = false,
                isDeleteVisible = isDeleteVisible
            )
        }
    )

    @Composable
    fun Profile(
        editForm: ProfileContract.EditForm? = null,
        cards: List<PhotoCardUi> = listOf(card("p1", "Kim"))
    ) = ProfileUi(
        component = object : ProfileComponent {
            override val canNavigateBack = false
            override val photos = loaded(*cards.toTypedArray())
            override val collections = loaded<CollectionCardUi>()

            @Composable
            override fun getUiState() = ProfileContract.UiState(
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
        }
    )

    @Composable
    fun Settings() = SettingsUi(
        component = object : SettingsComponent {
            @Composable
            override fun getUiState() = SettingsContract.UiState(
                account = SettingsContract.Account(LONG_NAME, "jane@example.com", AvatarUi("Jane", "J", null)),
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
}