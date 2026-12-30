package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.animation.RollingNumber
import org.kimoteru.wallify.core.designsystem.ui.haptic.Haptic
import org.kimoteru.wallify.core.designsystem.ui.haptic.LocalHaptics

/** A drag stops at every fifth percent: finer steps are not seen and each of them is saved. */
private const val PERCENT_STEP = 5

/** The right end of the slider. */
private const val MAX_PERCENT = 100

/** The saved value follows a released slider within this time; until then the slider keeps its own. */
private val SaveTime = 300.milliseconds

/**
 * Slider of a strength in percent with its [label] and the value over it. [onChange] is called on every step of the
 * drag, so the result is seen at once. The slider shows its own value while it is dragged: the saved one comes back a
 * little later and would pull the thumb from under the finger.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassSlider(
    modifier: Modifier = Modifier,
    label: String,
    percent: Int,
    percentText: @Composable (Int) -> String,
    onChange: (Int) -> Unit
) {
    val haptics = LocalHaptics.current
    val state = remember { SliderState(percent.toFloat(), MAX_PERCENT / PERCENT_STEP - 1, 0f..MAX_PERCENT.toFloat()) }
    val shown = state.value.roundToInt()

    LaunchedEffect(percent, state.isDragging) {
        if (!state.isDragging) {
            delay(SaveTime)
            state.value = percent.toFloat()
        }
    }

    Column(modifier = modifier) {
        SliderLabel(label = label, valueText = percentText(shown), value = shown)

        Slider(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = label },
            state = state,
            onValueChange = { value ->
                val next = (value / PERCENT_STEP).roundToInt() * PERCENT_STEP
                val isChanged = next != state.value.roundToInt()
                state.value = next.toFloat()
                if (isChanged) {
                    haptics.play(Haptic.Choice)
                    onChange(next)
                }
            },
            thumb = { SliderThumb(isDragging = state.isDragging) },
            track = { SliderTrack(fraction = shown.toFloat() / MAX_PERCENT) }
        )
    }
}

/** The name of the slider and the value it shows, over it. */
@Composable
private fun SliderLabel(
    label: String,
    valueText: String,
    value: Int
) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    // The slider itself is named by the label, a screen reader needs no separate text.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { },
        horizontalArrangement = Arrangement.spacedBy(appPadding.small)
    ) {
        Text(
            modifier = Modifier.weight(1f),
            text = label,
            style = appTypography.h6.medium,
            color = appColor.text.title
        )

        RollingNumber(
            text = valueText,
            value = value.toLong(),
            style = appTypography.h6.medium,
            color = appColor.text.subtitle
        )
    }
}

/** The round handle of the slider. */
@Composable
private fun SliderThumb(isDragging: Boolean) {
    val appSize = AppTheme.size
    val appColor = AppTheme.color
    val appScale = AppTheme.scale
    val appBorderWidth = AppTheme.borderWidth
    val appDurationAnim = AppTheme.durationAnim

    // The finger covers the thumb, so it grows from under it.
    val scale = animateFloatAsState(
        targetValue = if (isDragging) appScale.small else appScale.base,
        animationSpec = tween(appDurationAnim.smallExtra),
        label = "sliderThumbScale"
    )

    Box(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .size(appSize.slider.thumb)
            .background(appColor.basic.white, CircleShape)
            .border(appBorderWidth.small, appColor.glass.edge, CircleShape)
    )
}

/** The line of the slider, filled up to the [fraction] of its value. */
@Composable
private fun SliderTrack(fraction: Float) {
    val appSize = AppTheme.size
    val appColor = AppTheme.color

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(appSize.slider.track)
            .clip(CircleShape)
            .background(appColor.glass.elevated),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .height(appSize.slider.track)
                .background(appColor.basic.primary)
        )
    }
}