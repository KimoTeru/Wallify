package org.kimoteru.wallify.feature.root.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import kotlin.test.Test
import kotlin.test.assertEquals
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.animateAlpha
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.animateColor
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.animateFloat
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.animatedBackground

/**
 * An animated value reaches its new target with nothing else on the screen to compose it again. A label that follows
 * the target breaks exactly this: the value changes and the screen keeps the old one.
 */
@OptIn(ExperimentalTestApi::class)
class AnimatedValuesTest {

    @Test
    fun colorReachesItsTarget() = assertTurnsRed { isOn ->
        Box(Modifier.fillMaxSize().background(animateColor(if (isOn) Color.Red else Color.Blue)))
    }

    @Test
    fun backgroundReachesItsTarget() = assertTurnsRed { isOn ->
        Box(Modifier.fillMaxSize().animatedBackground(if (isOn) Color.Red else Color.Blue))
    }

    @Test
    fun floatReachesItsTarget() = assertTurnsRed { isOn ->
        val fraction = animateFloat(if (isOn) 1f else 0f)
        Box(Modifier.fillMaxSize().background(lerp(Color.Blue, Color.Red, fraction)))
    }

    @Test
    fun alphaReachesItsTarget() = assertTurnsRed { isOn ->
        val fraction = animateAlpha(targetValue = if (isOn) 1f else 0f, visible = true)
        Box(Modifier.fillMaxSize().background(lerp(Color.Blue, Color.Red, fraction)))
    }

    private fun assertTurnsRed(content: @Composable (isOn: Boolean) -> Unit) {
        var isOn by mutableStateOf(false)

        screenTest(screen = { content(isOn) }) {
            isOn = true
            waitForIdle()

            assertEquals(Color.Red, onRoot().captureToImage().toPixelMap()[50, 50])
        }
    }
}