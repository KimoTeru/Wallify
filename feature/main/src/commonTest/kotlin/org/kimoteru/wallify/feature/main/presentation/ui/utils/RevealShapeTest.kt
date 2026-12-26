package org.kimoteru.wallify.feature.main.presentation.ui.utils

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.Tab

class RevealShapeTest {

    private val angles = (0 until 360).map { degree -> (degree * PI / 180).toFloat() }

    @Test
    fun openedShapeCoversTheWholeScreenFromAnyPlace() {
        val size = Size(width = 400f, height = 900f)

        listOf(Offset.Zero, Offset(200f, 880f), Offset(400f, 450f), Offset(-20f, 950f)).forEach { origin ->
            val farthest = listOf(0f to 0f, 400f to 0f, 0f to 900f, 400f to 900f)
                .maxOf { (x, y) -> hypot(x - origin.x, y - origin.y) }

            Tab.entries.map { tab -> tab.revealShape() }.forEach { shape ->
                assertTrue(angles.all { angle -> shape.radius(angle, progress = 1f, size, origin) >= farthest - 0.5f })
            }
        }
    }

    @Test
    fun closedShapeIsAPointAndAHalfOpenOneIsNotACircle() {
        val shape = RevealShape(lobes = 8, depth = 0.2f, turn = 1f)
        val size = Size(width = 400f, height = 900f)

        assertTrue(angles.all { angle -> shape.radius(angle, progress = 0f, size, Offset.Zero) == 0f })

        val radii = angles.map { angle -> shape.radius(angle, progress = 0.5f, size, Offset.Zero) }
        assertTrue(radii.max() > radii.min() * 1.2f)
    }

    @Test
    fun everyTabOpensInItsOwnShapeAndTheRandomOneInANewEachTime() {
        val steady = (Tab.entries - Tab.Random).map { tab -> tab.revealShape() }

        assertEquals(steady.size, steady.distinct().size)
        assertNotEquals(1, List(20) { Tab.Random.revealShape() }.distinct().size)
    }
}