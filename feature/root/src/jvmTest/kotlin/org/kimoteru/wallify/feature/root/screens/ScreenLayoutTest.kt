package org.kimoteru.wallify.feature.root.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppPaddings
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppSizes
import org.kimoteru.wallify.core.designsystem.ui.window.WindowCaption
import org.kimoteru.wallify.core.model.wallpaper.LockScreenWallpaper
import org.kimoteru.wallify.core.testing.ui.forgetLastPress
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionForm
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract

@OptIn(ExperimentalTestApi::class)
abstract class ScreenLayoutTest internal constructor(private val window: TestWindow) {

    @Test
    fun signInFits() = everywhere { SampleScreens.Auth() }

    @Test
    fun feedFits() = everywhere { SampleScreens.Feed(isFiltersVisible = false) }

    @Test
    fun filtersFit() = everywhere { SampleScreens.Feed(isFiltersVisible = true) }

    @Test
    fun topicsFit() = everywhere { SampleScreens.Topics() }

    @Test
    fun randomPhotosFit() = everywhere { SampleScreens.Random() }

    @Test
    fun photoFits() = everywhere { SampleScreens.Photo() }

    /** A phone on its side hides the details at first. */
    @Test
    fun detailsOfAPhotoFit() = everywhere(
        prepare = {
            val buttons = onAllNodes(
                hasContentDescription("Show the details") or hasContentDescription("Показать сведения")
            )
            repeat(buttons.fetchSemanticsNodes().size) { index -> buttons[index].performClick() }
        }
    ) {
        SampleScreens.Photo()
    }

    @Test
    fun wallpaperChoiceFits() = LockScreenWallpaper.entries.forEach { lockScreen ->
        everywhere {
            SampleScreens.Photo(
                wallpaper = PhotoContract.WallpaperUi(
                    lockScreen = lockScreen,
                    screenRatio = 0.5f,
                    time = SampleTime
                )
            )
        }
    }

    @Test
    fun profileFits() = everywhere { SampleScreens.Profile(editForm = null) }

    @Test
    fun profileFormFits() = everywhere { SampleScreens.Profile(editForm = ProfileContract.EditForm.of(user())) }

    @Test
    fun settingsFit() = everywhere { SampleScreens.Settings() }

    /** Only the sections on screen are composed, so a very tall window shows the rest of them. */
    @Test
    fun everySectionOfTheSettingsFits() = everywhere(height = 7_000f) { SampleScreens.Settings() }

    @Test
    fun collectionsFit() = everywhere { SampleScreens.Collections(form = null) }

    @Test
    fun collectionFormFits() = everywhere {
        SampleScreens.Collections(form = CollectionForm(title = SampleScreens.LONG_NAME))
    }

    @Test
    fun collectionFits() = everywhere { SampleScreens.Collection(isDeleteVisible = false) }

    @Test
    fun removalOfACollectionFits() = everywhere { SampleScreens.Collection(isDeleteVisible = true) }

    private fun everywhere(
        height: Float? = null,
        prepare: SkikoComposeUiTest.() -> Unit = {},
        screen: @Composable () -> Unit
    ) {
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
                        forgetLastPress()
                        prepare()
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

    private companion object {
        /** Night or day and the scale of the font: the colors change no sizes, so the largest font needs only one. */
        val Looks = listOf(true to 1f, false to 1f, true to 2f)

        const val ROUNDING_PX = 2
        val HasTextLayout = SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult)
    }
}

/** A class per window: they run in processes of their own at the same time. */
class PhoneLayoutTest : ScreenLayoutTest(TestWindow.Phone)

@OptIn(ExperimentalTestApi::class)
class TabletLayoutTest : ScreenLayoutTest(TestWindow.Tablet) {

    /** The cards are narrower than the window and centered; the title starts over them, not at the window edge. */
    @Test
    fun titleOfTheSettingsStartsWhereTheCardsDo() = screenTest(
        window = TestWindow.Tablet,
        screen = { SampleScreens.Settings() }
    ) {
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
            "Curated" to { SampleScreens.Topics() },
            "Collections" to { SampleScreens.Collections(form = null) },
            "Random" to { SampleScreens.Random() },
            "Settings" to { SampleScreens.Settings() }
        )

        val caption = WindowCaption(height = AppPaddings().large, startWidth = AppSizes().avatar.profile)

        val tops = screens.map { (title, screen) ->
            var top = caption.height
            screenTest(window = TestWindow.Desktop, windowCaption = caption, screen = screen) {
                val bounds = onAllNodesWithText(title).onFirst().getUnclippedBoundsInRoot()

                assertEquals(AppPaddings().medium, bounds.left, title)
                assertTrue(bounds.top >= caption.height, title)
                top = bounds.top
            }
            top
        }

        assertEquals(1, tops.distinct().size, "the title jumps between the tabs: $tops")
    }
}

class ShortLayoutTest : ScreenLayoutTest(TestWindow.Short)

class SmallPhoneLayoutTest : ScreenLayoutTest(TestWindow.SmallPhone)

class SmallPhoneLandscapeLayoutTest : ScreenLayoutTest(TestWindow.SmallPhoneLandscape)

class TabletLandscapeLayoutTest : ScreenLayoutTest(TestWindow.TabletLandscape)

class MonitorLayoutTest : ScreenLayoutTest(TestWindow.Monitor)