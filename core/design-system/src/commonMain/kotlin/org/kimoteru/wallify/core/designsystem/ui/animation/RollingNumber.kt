package org.kimoteru.wallify.core.designsystem.ui.animation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntOffset
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.compositions.tabularNumbers

/**
 * A number whose digits roll like the ones of an odometer: up when it grows, down when it gets less. Only the digits
 * that have changed move; what is not a digit ("1.2k", "45%") stands still. [value] tells which way to roll.
 */
@Composable
fun RollingNumber(
    modifier: Modifier = Modifier,
    text: String,
    value: Long,
    style: TextStyle,
    color: Color
) {
    val appDurationAnim = AppTheme.durationAnim

    // A screen reader hears the number as a whole, not digit by digit.
    Row(modifier = modifier.clearAndSetSemantics { contentDescription = text }) {
        text.forEachIndexed { index, char ->
            // Counted from the end: 99 → 100 adds a digit on the left, and the units stay the units.
            key(text.length - index) {
                AnimatedContent(
                    targetState = Digit(char = char, value = value),
                    contentKey = { digit -> digit.char },
                    transitionSpec = {
                        val direction = if (targetState.value >= initialState.value) 1 else -1
                        val slide = tween<IntOffset>(appDurationAnim.small)
                        val fade = tween<Float>(appDurationAnim.small)

                        (slideInVertically(slide) { height -> height * direction } + fadeIn(fade))
                            .togetherWith(slideOutVertically(slide) { height -> -height * direction } + fadeOut(fade))
                            .using(SizeTransform(clip = true))
                    },
                    label = "rollingDigit"
                ) { digit ->
                    Text(text = digit.char.toString(), style = style.tabularNumbers(), color = color)
                }
            }
        }
    }
}

/** A character of the number and the number it is a part of, which tells the way it rolls. */
private data class Digit(val char: Char, val value: Long)