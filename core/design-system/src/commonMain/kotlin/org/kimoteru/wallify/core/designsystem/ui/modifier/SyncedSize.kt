package org.kimoteru.wallify.core.designsystem.ui.modifier

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize

/** Which sides of synced elements are made equal. */
enum class SyncMode {
    WIDTH,
    HEIGHT,
    BOTH
}

/** Which of the two synced elements. */
enum class SyncedSizeSlotType2 {
    FIRST,
    SECOND
}

/** The measured size of an element, `null` until it is measured. */
@Immutable
data class MeasuredSize(val value: DpSize? = null)

/** Two elements that take the size of the larger one. */
@Immutable
data class SyncedSizeGroup2(
    val first: MeasuredSize = MeasuredSize(),
    val second: MeasuredSize = MeasuredSize(),
    val synced: DpSize? = null,
    val mode: SyncMode = SyncMode.BOTH
) {
    /** The group after the first element is measured. */
    fun updateFirst(size: DpSize): SyncedSizeGroup2 {
        val next = copy(first = first.copy(value = size))
        return next.copy(synced = maxSyncedSizeOf(next.first, next.second))
    }

    /** The group after the second element is measured. */
    fun updateSecond(size: DpSize): SyncedSizeGroup2 {
        val next = copy(second = second.copy(value = size))
        return next.copy(synced = maxSyncedSizeOf(next.first, next.second))
    }

    /** The group after the element of [slot] is measured. */
    fun update(slot: SyncedSizeSlotType2, size: DpSize): SyncedSizeGroup2 = when (slot) {
        SyncedSizeSlotType2.FIRST -> updateFirst(size)
        SyncedSizeSlotType2.SECOND -> updateSecond(size)
    }
}

/** The largest width and height among the measured sizes. */
fun maxSyncedSizeOf(vararg measured: MeasuredSize): DpSize? {
    val filtered = measured.mapNotNull { it.value }

    return if (filtered.isEmpty()) {
        null
    } else {
        DpSize(filtered.maxOf { it.width }, filtered.maxOf { it.height })
    }
}

/** Reports the own size of the element while it is not known yet. */
fun Modifier.trackMeasuredSize(
    measured: MeasuredSize,
    density: Density,
    onMeasured: (DpSize) -> Unit
): Modifier = applyIf(measured.value == null) {
    onSizeChanged { size ->
        with(density) { onMeasured(DpSize(size.width.toDp(), size.height.toDp())) }
    }
}

/** Gives the element the [synced] size on the sides of [mode]. */
fun Modifier.applySyncedSize(
    synced: DpSize?,
    mode: SyncMode = SyncMode.BOTH
): Modifier = applyIfNotNull {
    synced?.let { s ->
        val target = when (mode) {
            SyncMode.WIDTH -> DpSize(s.width, Dp.Unspecified)
            SyncMode.HEIGHT -> DpSize(Dp.Unspecified, s.height)
            SyncMode.BOTH -> s
        }

        size(target)
    }
}

/** Measures the element and then gives it the size synced with the others. */
fun Modifier.syncedSize(
    measured: MeasuredSize,
    synced: DpSize?,
    density: Density,
    onMeasured: (DpSize) -> Unit,
    applyMode: SyncMode = SyncMode.BOTH
): Modifier = this
    .trackMeasuredSize(
        measured = measured,
        density = density,
        onMeasured = onMeasured
    )
    .applySyncedSize(synced, applyMode)

/** [syncedSize] for one of the two elements of a [group]. */
fun Modifier.syncedSize2(
    group: SyncedSizeGroup2,
    slot: SyncedSizeSlotType2,
    density: Density,
    onMeasured: (DpSize) -> Unit
): Modifier = syncedSize(
    measured = when (slot) {
        SyncedSizeSlotType2.FIRST -> group.first
        SyncedSizeSlotType2.SECOND -> group.second
    },
    synced = group.synced,
    density = density,
    onMeasured = onMeasured,
    applyMode = group.mode
)