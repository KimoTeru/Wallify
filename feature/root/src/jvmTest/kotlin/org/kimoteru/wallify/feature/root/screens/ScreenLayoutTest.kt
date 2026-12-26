package org.kimoteru.wallify.feature.root.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppPaddings
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppSizes
import org.kimoteru.wallify.core.designsystem.ui.window.WindowCaption
import org.kimoteru.wallify.core.model.stats.EndpointStat
import org.kimoteru.wallify.core.model.stats.RateLimit
import org.kimoteru.wallify.core.model.stats.StatSeries
import org.kimoteru.wallify.core.model.stats.Statistics
import org.kimoteru.wallify.core.model.topic.Topic
import org.kimoteru.wallify.core.model.wallpaper.LockScreenWallpaper
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.core.presentation.photo.AvatarUi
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

/** Every screen in every window, language and color scheme, and with the largest font: no text is cut off. */
@OptIn(ExperimentalTestApi::class)
abstract class ScreenLayoutTest internal constructor(private val window: TestWindow) {

    @Test
    fun signInFits() = everywhere { Auth() }

    @Test
    fun feedFits() = everywhere { Feed(isFiltersVisible = false) }

    @Test
    fun filtersFit() = everywhere { Feed(isFiltersVisible = true) }

    @Test
    fun topicsFit() = everywhere { Topics() }

    @Test
    fun randomPhotosFit() = everywhere { Random() }

    @Test
    fun photoFits() = everywhere { Photo() }

    @Test
    fun wallpaperChoiceFits() = LockScreenWallpaper.entries.forEach { lockScreen ->
        everywhere {
            Photo(
                wallpaper = PhotoContract.WallpaperUi(
                    lockScreen = lockScreen,
                    screenRatio = 0.5f,
                    time = SampleTime
                )
            )
        }
    }

    @Test
    fun profileFits() = everywhere { Profile(editForm = null) }

    @Test
    fun profileFormFits() = everywhere { Profile(editForm = ProfileContract.EditForm.of(user())) }

    @Test
    fun settingsFit() = everywhere { Settings() }

    /** Only the sections on screen are composed, so a very tall window shows the rest of them. */
    @Test
    fun everySectionOfTheSettingsFits() = everywhere(height = 7_000f) { Settings() }

    @Test
    fun collectionsFit() = everywhere { Collections(form = null) }

    @Test
    fun collectionFormFits() = everywhere { Collections(form = CollectionForm(title = LONG_NAME)) }

    @Test
    fun collectionFits() = everywhere { Collection(isDeleteVisible = false) }

    @Test
    fun removalOfACollectionFits() = everywhere { Collection(isDeleteVisible = true) }

    private fun everywhere(height: Float? = null, screen: @Composable () -> Unit) {
        val problems = buildList {
            listOf("en", "ru").forEach { language ->
                Looks.forEach { (isDarkTheme, fontScale) ->
                    screenTest(
                        window = window,
                        height = height ?: window.height,
                        languageTag = language,
                        isDarkTheme = isDarkTheme,
                        fontScale = fontScale,
                        screen = screen
                    ) {
                        waitForIdle()
                        cutTexts().forEach { text ->
                            add("$window $language dark=$isDarkTheme x$fontScale: $text")
                        }
                    }
                }
            }
        }

        assertEquals(emptyList(), problems)
    }

    /** Texts that do not fit and end without an ellipsis. */
    private fun SkikoComposeUiTest.cutTexts(): List<String> = onAllNodes(HasTextLayout, useUnmergedTree = true)
        .fetchSemanticsNodes()
        .mapNotNull { node -> node.textLayout() }
        .filter { layout -> layout.layoutInput.overflow == TextOverflow.Clip && layout.isCut() }
        .map { layout -> layout.layoutInput.text.text }

    /** `hasVisualOverflow` is also set by a fraction of a pixel lost in rounding, so the sizes are compared here. */
    private fun TextLayoutResult.isCut(): Boolean =
        multiParagraph.didExceedMaxLines ||
            multiParagraph.height > size.height + ROUNDING_PX ||
            (0 until lineCount).any { line ->
                getLineRight(line) - getLineLeft(line) > size.width + ROUNDING_PX ||
                    (layoutInput.density.fontScale == 1f && breaksAWord(line))
            }

    /**
     * The line ends in the middle of a word: the word alone is wider than its place. With the largest font that is
     * accepted, all of the text can still be read.
     */
    private fun TextLayoutResult.breaksAWord(line: Int): Boolean {
        val text = layoutInput.text.text
        val end = getLineEnd(line)

        return end in 1 until text.length && text[end - 1].isLetterOrDigit() && text[end].isLetterOrDigit()
    }

    private fun SemanticsNode.textLayout(): TextLayoutResult? {
        val results = mutableListOf<TextLayoutResult>()
        config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
        return results.firstOrNull()
    }

    @Composable
    private fun Auth() = AuthUi(
        component = object : AuthComponent {
            @Composable
            override fun getUiState() = AuthContract.UiState(isSigningIn = true)
        }
    )

    @Composable
    private fun Feed(isFiltersVisible: Boolean) = FeedUi(
        component = object : FeedComponent {
            override val canNavigateBack = false
            override val photos = loaded(card("p1", LONG_NAME), card("p2", "Lee"))
            override val collections = loaded<CollectionCardUi>()
            override val users = loaded<UserCardUi>()
            override val topics = loaded(topicCard("nature", LONG_NAME), topicCard("travel", "Travel"))
            override val showcase = loaded(collectionCard("7", LONG_NAME), collectionCard("8", "Sky"))

            @Composable
            override fun getUiState() = FeedContract.UiState(isFiltersVisible = isFiltersVisible)
        }
    )

    @Composable
    internal fun Topics() = TopicsUi(
        component = object : TopicsComponent {
            override val topics = loaded(
                Topic("t1", "nature", "Nature and its patterns", null, 1, coverPhoto = null, isIllustration = false)
            )
            override val photos = loaded(card("p1", LONG_NAME))

            @Composable
            override fun getUiState() = TopicsContract.UiState(selectedSlug = "nature")
        }
    )

    @Composable
    internal fun Random() = RandomUi(
        component = object : RandomComponent {
            @Composable
            override fun getUiState() = RandomContract.UiState(photos = listOf(card("p1", LONG_NAME)))
        }
    )

    @Composable
    private fun Photo(wallpaper: PhotoContract.WallpaperUi? = null) = PhotoUi(
        component = object : PhotoComponent {
            @Composable
            override fun getUiState() = PhotoContract.UiState(
                photo = photo(),
                image = PhotoContract.PhotoImageUi("p1", "", "", "", "", colorArgb = 0xFF336699L, aspectRatio = 1.5f),
                author = AvatarUi(name = LONG_NAME, initials = "J", imageUrl = null),
                collections = listOf(collection("1", LONG_NAME), collection("2", "Sky")),
                wallpaper = wallpaper,
                isLoading = false
            )
        }
    )

    @Composable
    internal fun Collections(form: CollectionForm?) = CollectionsUi(
        component = object : CollectionsComponent {
            override val collections = loaded(collectionCard("1", LONG_NAME), collectionCard("2", "Sky"))

            @Composable
            override fun getUiState() = CollectionsContract.UiState(form = form)
        }
    )

    @Composable
    private fun Collection(isDeleteVisible: Boolean) = CollectionUi(
        component = object : CollectionComponent {
            override val photos = loaded(card("p1", LONG_NAME))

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
    private fun Profile(editForm: ProfileContract.EditForm?) = ProfileUi(
        component = object : ProfileComponent {
            override val canNavigateBack = false
            override val photos = loaded(card("p1", "Kim"))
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
    internal fun Settings() = SettingsUi(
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

    private companion object {
        /** Night or day and the scale of the font: the colors change no sizes, so the largest font needs only one. */
        val Looks = listOf(true to 1f, false to 1f, true to 2f)

        const val ROUNDING_PX = 2
        const val LONG_NAME = "Jane Example of the Very Long Family Name"
        val HasTextLayout = SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult)
    }
}

/** A class per window: they run in processes of their own at the same time. */
class PhoneLayoutTest : ScreenLayoutTest(TestWindow.Phone)

@OptIn(ExperimentalTestApi::class)
class TabletLayoutTest : ScreenLayoutTest(TestWindow.Tablet) {

    /** The cards are narrower than the window and centered; the title starts over them, not at the window edge. */
    @Test
    fun titleOfTheSettingsStartsWhereTheCardsDo() = screenTest(window = TestWindow.Tablet, screen = { Settings() }) {
        val title = onAllNodesWithText("Settings").onFirst().getUnclippedBoundsInRoot()

        assertEquals((Dp(TestWindow.Tablet.width) - AppSizes().panel.contentMaxWidth) / 2, title.left)
    }
}

@OptIn(ExperimentalTestApi::class)
class DesktopLayoutTest : ScreenLayoutTest(TestWindow.Desktop) {

    /** The window buttons of macOS push a title down, not aside: it starts where the content under it does. */
    @Test
    fun titleStandsUnderTheWindowButtonsAtTheEdgeOfTheContent() {
        val screens = mapOf<String, @Composable () -> Unit>(
            "Curated" to { Topics() },
            "Collections" to { Collections(form = null) },
            "Random" to { Random() },
            "Settings" to { Settings() }
        )

        val gutter = AppPaddings().medium
        val caption = WindowCaption(height = AppPaddings().large, startWidth = AppSizes().avatar.profile)

        val tops = screens.map { (title, screen) ->
            var top = caption.height
            screenTest(window = TestWindow.Desktop, windowCaption = caption, screen = screen) {
                val bounds = onAllNodesWithText(title).onFirst().getUnclippedBoundsInRoot()

                assertEquals(gutter, bounds.left, title)
                assertTrue(bounds.top >= caption.height, title)
                top = bounds.top
            }
            top
        }

        assertEquals(1, tops.distinct().size, "the title jumps between the tabs: $tops")
    }
}

class ShortLayoutTest : ScreenLayoutTest(TestWindow.Short)