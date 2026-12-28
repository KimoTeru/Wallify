package org.kimoteru.wallify.core.designsystem.ui.photo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import org.kimoteru.wallify.core.designsystem.componentTest
import org.kimoteru.wallify.core.designsystem.movingTest
import org.kimoteru.wallify.core.designsystem.picture
import org.kimoteru.wallify.core.designsystem.press
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.DarkAppTheme
import org.kimoteru.wallify.core.designsystem.theme.LightAppTheme
import org.kimoteru.wallify.core.designsystem.ui.animation.progress.DefaultLoadingCard
import org.kimoteru.wallify.core.designsystem.ui.full_screen_loader.DefaultFullScreenLoader
import org.kimoteru.wallify.core.designsystem.ui.indicator.DefaultProgressIndicator
import org.kimoteru.wallify.core.designsystem.ui.pull_to_refresh.AppendIndicator
import org.kimoteru.wallify.core.designsystem.ui.pull_to_refresh.rememberRefreshIndicator
import org.kimoteru.wallify.core.designsystem.ui.shimmer.ShimmerBox

@OptIn(ExperimentalTestApi::class)
class LoadingAndGridTest {

    @Test
    fun everyLoaderMoves() = movingTest(
        content = {
            Column {
                ShimmerBox(modifier = Modifier.testTag("shimmer").size(200.dp, 60.dp))
                DefaultLoadingCard(modifier = Modifier.testTag("card").size(60.dp))
                DefaultFullScreenLoader(modifier = Modifier.testTag("loader").size(120.dp), showBackground = true)
                DefaultProgressIndicator(modifier = Modifier.testTag("ring"), isCompleted = false)
                Box(modifier = Modifier.testTag("append")) { AppendIndicator() }
            }
        }
    ) {
        val moments = List(8) {
            mainClock.advanceTimeBy(230)
            LOADERS.associateWith { picture(it) }
        }

        LOADERS.forEach { tag -> assertTrue(moments.map { it[tag] }.toSet().size > 1, tag) }
    }

    @Test
    fun cardNamesItsAuthorOnlyInAList() {
        var mode by mutableStateOf(PhotoGridMode.List)
        var presses = 0

        componentTest(
            content = {
                PhotoCard(
                    modifier = Modifier.width(200.dp),
                    imageUrl = "",
                    lowImageUrl = null,
                    aspectRatio = 1f,
                    colorArgb = 0xFF336699,
                    authorName = "Jane Example",
                    authorInitials = "JE",
                    authorAvatarUrl = null,
                    mode = mode,
                    onClick = { presses++ }
                )
            }
        ) {
            onNodeWithText("Jane Example", useUnmergedTree = true).assertIsDisplayed()

            mode = PhotoGridMode.Masonry
            waitForIdle()
            onNodeWithText("Jane Example", useUnmergedTree = true).assertDoesNotExist()
            press("Jane Example")
            assertEquals(1, presses)
        }
    }

    @Test
    fun placeOfACardHasItsShape() = componentTest(
        content = {
            Column {
                PhotoGridMode.entries.forEach { mode ->
                    PhotoCardPlaceholder(modifier = Modifier.testTag(mode.name).size(100.dp), mode = mode)
                }
                PhotoCardPlaceholder(modifier = Modifier.testTag("own").width(200.dp), aspectRatio = 2f)
            }
        }
    ) {
        val own = onNodeWithTag("own").getUnclippedBoundsInRoot()
        assertEquals(own.width, own.height * 2)
        PhotoGridMode.entries.forEach { onNodeWithTag(it.name).assertIsDisplayed() }
    }

    /** A finger that goes back up before it lets go has changed its mind. */
    @Test
    fun listIsRefreshedByAPullButNotByOneTakenBack() {
        var refreshes = 0

        componentTest(
            content = {
                val indicator = rememberRefreshIndicator(isRefreshing = false, onRefresh = { refreshes++ })
                PhotoGridLayout(modifier = Modifier.testTag("grid"), refreshIndicator = indicator) {
                    items(3) { Text(modifier = Modifier.fillMaxWidth().height(100.dp), text = "Card $it") }
                }
            }
        ) {
            onNodeWithTag("grid").performTouchInput {
                down(Offset(200f, 100f))
                repeat(10) { moveBy(Offset(0f, 60f)) }
                repeat(10) { moveBy(Offset(0f, -60f)) }
                up()
            }
            waitForIdle()
            assertEquals(0, refreshes)

            onNodeWithTag("grid").performTouchInput {
                down(Offset(200f, 100f))
                repeat(10) { moveBy(Offset(0f, 60f)) }
                up()
            }
            waitForIdle()
            assertEquals(1, refreshes)
        }
    }

    @Test
    fun partOfAScreenMayHaveItsOwnScheme() = componentTest(
        content = {
            Column {
                LightAppTheme { Scheme("light") }
                DarkAppTheme { Scheme("dark") }
            }
        }
    ) {
        assertNotEquals(picture("light"), picture("dark"))
        assertTrue(picture("light").first().red > picture("dark").first().red)
    }

    @Composable
    private fun Scheme(tag: String) {
        Box(modifier = Modifier.testTag(tag).size(20.dp).background(AppTheme.color.basic.background))
    }

    private companion object {
        val LOADERS = listOf("shimmer", "card", "loader", "ring", "append")
    }
}