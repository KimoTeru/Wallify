package org.kimoteru.wallify.core.designsystem.ui.chart

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.withAlpha

/**
 * Column chart of a short series, e.g. requests per day for a month, the oldest value first. Bars are as high as
 * their share of the largest value; [highlightIndex] (the last value by default, e.g. today) is drawn in
 * [highlightColor]. [maxLabel] is shown over the chart, [startLabel] and [endLabel] under its edges. The chart is one
 * element for accessibility: it reads [contentDescription] instead of the labels.
 */
@Composable
fun BarChart(
    modifier: Modifier = Modifier,
    values: List<Long>,
    startLabel: String,
    endLabel: String,
    maxLabel: String,
    contentDescription: String,
    highlightIndex: Int = values.lastIndex,
    barColor: Color = AppTheme.color.basic.primary.withAlpha(AppTheme.alpha.medium),
    highlightColor: Color = AppTheme.color.basic.primary,
    trackColor: Color = AppTheme.color.glass.divider,
    labelStyle: TextStyle = AppTheme.typography.h8.medium,
    labelColor: Color = AppTheme.color.text.subtitle
) {
    val appSize = AppTheme.size
    val appPadding = AppTheme.padding

    val growth = rememberGrowth()

    Column(
        modifier = modifier.clearAndSetSemantics { this.contentDescription = contentDescription },
        verticalArrangement = Arrangement.spacedBy(appPadding.smallExtra)
    ) {
        Text(
            modifier = Modifier.fillMaxWidth(),
            text = maxLabel,
            style = labelStyle,
            color = labelColor,
            textAlign = TextAlign.End,
            maxLines = 1
        )

        val bars = Bars(
            values = values,
            highlightIndex = highlightIndex,
            barColor = barColor,
            highlightColor = highlightColor,
            trackColor = trackColor,
            gap = appSize.chart.barChartGap,
            minHeight = appSize.chart.barChartMinBarHeight
        )

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(appSize.chart.barChartHeight)
        ) {
            if (values.isNotEmpty()) drawBars(bars, growth.value)
        }

        BarChartEdges(startLabel, endLabel, labelStyle, labelColor)
    }
}

/** What [BarChart] draws and how. */
private class Bars(
    /** The series, the oldest value first. */
    val values: List<Long>,
    /** The bar drawn in [highlightColor]. */
    val highlightIndex: Int,
    /** The color of a usual bar. */
    val barColor: Color,
    /** The color of the highlighted bar. */
    val highlightColor: Color,
    /** The color of the mark that stands for a zero. */
    val trackColor: Color,
    /** The space between two bars. */
    val gap: Dp,
    /** The height a zero or a very small value still has. */
    val minHeight: Dp
)

/** Draws the bars, grown to the [growth] share of their height. */
private fun DrawScope.drawBars(bars: Bars, growth: Float) {
    val maxValue = bars.values.max().coerceAtLeast(1L).toFloat()
    val gap = bars.gap.toPx()
    val minBarHeight = bars.minHeight.toPx()
    val barWidth = ((size.width - gap * (bars.values.size - 1)) / bars.values.size).coerceAtLeast(1f)
    val radius = CornerRadius(barWidth / 2, barWidth / 2)

    bars.values.forEachIndexed { index, value ->
        val barHeight = (value / maxValue * size.height * growth).coerceAtLeast(minBarHeight)
        drawRoundRect(
            color = when {
                index == bars.highlightIndex -> bars.highlightColor
                value > 0L -> bars.barColor
                else -> bars.trackColor
            },
            topLeft = Offset(x = index * (barWidth + gap), y = size.height - barHeight),
            size = Size(width = barWidth, height = barHeight),
            cornerRadius = radius
        )
    }
}

/** The labels under the two edges of [BarChart]. */
@Composable
private fun BarChartEdges(
    startLabel: String,
    endLabel: String,
    labelStyle: TextStyle,
    labelColor: Color
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            modifier = Modifier.weight(1f),
            text = startLabel,
            style = labelStyle,
            color = labelColor,
            maxLines = 1
        )

        Text(
            modifier = Modifier.weight(1f),
            text = endLabel,
            style = labelStyle,
            color = labelColor,
            textAlign = TextAlign.End,
            maxLines = 1
        )
    }
}