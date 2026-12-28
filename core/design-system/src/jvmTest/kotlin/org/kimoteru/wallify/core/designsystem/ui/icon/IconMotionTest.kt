package org.kimoteru.wallify.core.designsystem.ui.icon

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class IconMotionTest {

    private val icons: List<ImageVector> = AppIcons::class.java.methods
        .filter { method -> method.returnType == ImageVector::class.java }
        .map { method -> method.invoke(AppIcons) as ImageVector }

    /** Otherwise the icon jumps when its motion is over. */
    @Test
    fun everyMotionEndsInTheDrawnLook() = runComposeUiTest {
        icons.forEach { icon ->
            val gap = difference(render(icon, moment = 0.999f), render(icon, moment = 1f))

            assertTrue(gap < JUMP, "${icon.name} jumps at the end: $gap")
        }
    }

    /** Otherwise the icon jumps when it is pressed, and at every turn of a loop. */
    @Test
    fun everyMotionStartsFromTheDrawnLookUnlessTheIconIsDrawnIn() = runComposeUiTest {
        icons.filterNot { icon -> iconMotion(icon.name).isDrawnIn }.forEach { icon ->
            val gap = difference(render(icon, moment = 0f), render(icon, moment = 1f))

            assertTrue(gap < JUMP, "${icon.name} jumps at the start: $gap")
        }
    }

    @Test
    fun everyIconMoves() = runComposeUiTest {
        icons.forEach { icon ->
            val rest = render(icon, moment = 1f)
            val change = MOMENTS.maxOf { moment -> difference(render(icon, moment), rest) }

            assertTrue(change > JUMP, "${icon.name} stands still: $change")
        }
    }

    @Test
    fun drawnInIconStartsFromNothing() = runComposeUiTest {
        val start = render(AppIcons.Check, moment = 0f)

        assertTrue(start.all { alpha -> alpha == 0f })
    }

    private fun render(icon: ImageVector, moment: Float): List<Float> {
        val bitmap = ImageBitmap(SIDE, SIDE)
        CanvasDrawScope().draw(
            density = Density(1f),
            layoutDirection = LayoutDirection.Ltr,
            canvas = Canvas(bitmap),
            size = Size(SIDE.toFloat(), SIDE.toFloat())
        ) {
            drawIcon(parts = icon.toParts(), motion = iconMotion(icon.name), moment = moment, tint = Color.Black)
        }

        val pixels = bitmap.toPixelMap()
        return List(SIDE * SIDE) { index -> pixels[index % SIDE, index / SIDE].alpha }
    }

    /** Share of the ink of the icon that is in another place. */
    private fun difference(first: List<Float>, second: List<Float>): Float =
        first.zip(second).sumOf { (one, other) -> abs(one - other).toDouble() }.toFloat() / second.sum()

    private companion object {
        const val SIDE = 96
        const val JUMP = 0.04f
        val MOMENTS = listOf(0.25f, 0.5f, 0.75f)
    }
}