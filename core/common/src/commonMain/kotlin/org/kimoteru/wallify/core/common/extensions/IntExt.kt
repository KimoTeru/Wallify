package org.kimoteru.wallify.core.common.extensions

/** One and a half times the number, to derive one size from another; the fraction is dropped. */
val Int.times1_5: Int get() = (this * 1.5f).toInt()

/** Twice the number. */
val Int.times2: Int get() = this * 2

/** Three times the number. */
val Int.times3: Int get() = this * 3

/** Four times the number. */
val Int.times4: Int get() = this * 4

/** Half of the number, rounded to zero. */
val Int.half: Int get() = this / 2

/** A quarter of the number, rounded to zero. */
val Int.quarter: Int get() = this / 4

/** A fifth of the number, rounded to zero. */
val Int.fifth: Int get() = this / 5

/** Whether there is a number and it is even. */
val Int?.isPair: Boolean get() = this != null && this % 2 == 0

/** Whether there is a number above zero. */
val Int?.isMoreZero: Boolean get() = this != null && this > 0

/** Whether there is a number above one. */
val Int?.isMoreOne: Boolean get() = this != null && this > 1

/** Whether the number is zero; a missing one is not. */
val Int?.isZero: Boolean get() = this != null && this == 0

/** Whether the number is one. */
val Int?.isOne: Boolean get() = this != null && this == 1

/** The number if it is above zero, to show a counter only when it counts something. */
val Int?.isMoreZeroValue: Int? get() = if (isMoreZero) this else null

/** The number if it is above one. */
val Int?.isMoreOneValue: Int? get() = if (isMoreOne) this else null

/** The number if it is zero. */
val Int?.isZeroValue: Int? get() = if (isZero) this else null

/** `null` instead of zero, for places where zero means "none". */
fun Int.zeroToNull() = if (isZero) null else this

/** `null` instead of a number that [converter] rejects. */
fun Int.toNullIf(converter: (Int) -> Boolean): Int? {
    return if (converter(this)) null else this
}