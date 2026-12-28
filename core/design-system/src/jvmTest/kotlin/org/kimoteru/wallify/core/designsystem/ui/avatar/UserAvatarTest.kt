package org.kimoteru.wallify.core.designsystem.ui.avatar

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertTrue
import org.kimoteru.wallify.core.designsystem.componentTest
import org.kimoteru.wallify.core.designsystem.picture

@OptIn(ExperimentalTestApi::class)
class UserAvatarTest {

    private val sizes = listOf(24.dp, 32.dp, 56.dp, 96.dp)

    @Test
    fun initialsTakeHalfOfAnAvatarOfAnySize() = sizes.forEach { size ->
        val share = widthOfLetters("JE", size)

        assertTrue(share in 0.4f..0.65f, "$size: $share")
    }

    @Test
    fun wideInitialsStayInsideTheCircle() = sizes.forEach { size ->
        val share = widthOfLetters("WM", size)

        assertTrue(share in 0.5f..0.75f, "$size: $share")
    }

    /** The circle does not grow with the font of the system, so the letters must not either. */
    @Test
    fun largeFontOfTheSystemDoesNotPushTheLettersOut() {
        val share = widthOfLetters("JE", size = 96.dp, fontScale = 2f)

        assertTrue(share in 0.4f..0.65f, "$share")
    }

    /** Share of the avatar from the leftmost to the rightmost point that differs from an avatar without letters. */
    private fun widthOfLetters(initials: String, size: Dp, fontScale: Float = 1f): Float {
        var share = 0f
        componentTest(
            content = {
                CompositionLocalProvider(LocalDensity provides Density(1f, fontScale)) {
                    Column {
                        listOf("letters" to initials, "blank" to "").forEach { (tag, text) ->
                            UserAvatar(Modifier.testTag(tag), imageUrl = null, initials = text, size = size)
                        }
                    }
                }
            }
        ) {
            val letters = picture("letters")
            val blank = picture("blank")
            val side = sqrt(letters.size.toFloat()).toInt()
            val columns = letters.indices.filter { letters[it] != blank[it] }.map { it % side }
            share = (columns.max() - columns.min() + 1f) / side
        }

        return share
    }
}