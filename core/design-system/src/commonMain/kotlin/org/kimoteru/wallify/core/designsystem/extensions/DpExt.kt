package org.kimoteru.wallify.core.designsystem.extensions

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** One and a half times a token, so that a screen needs no number of its own. */
val Dp.times1_5: Dp get() = (this.value * 1.5f).dp

/** Double of a token. */
val Dp.times2: Dp get() = (this.value * 2f).dp

/** Triple of a token. */
val Dp.times3: Dp get() = (this.value * 3f).dp

/** Four times a token. */
val Dp.times4: Dp get() = (this.value * 4f).dp

/** 50 % of a token, such as a radius from a height. */
val Dp.half: Dp get() = (this.value / 2f).dp

/** A part of a token split in three. */
val Dp.third: Dp get() = (this.value / 3f).dp

/** 25 % of a token. */
val Dp.quarter: Dp get() = (this.value / 4f).dp

/** 20 % of a token. */
val Dp.fifth: Dp get() = (this.value / 5f).dp

/** The larger of two sizes that may be unknown: `null` until both are measured. */
fun maxOf(a: Dp?, b: Dp?): Dp? {
    return if (a != null && b != null)
        maxOf(a.value, b.value).dp
    else null
}