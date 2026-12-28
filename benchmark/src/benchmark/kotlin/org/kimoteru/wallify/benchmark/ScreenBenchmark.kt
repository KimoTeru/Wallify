package org.kimoteru.wallify.benchmark

import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/**
 * Frames of every screen while it opens and is flung. `frameDurationCpuMs` is the work on one frame, `frameOverrunMs`
 * is how late the frame was: above zero the user sees a stutter. P50 is a usual frame, P99 is the worst of a hundred.
 */
@RunWith(Parameterized::class)
class ScreenBenchmark(private val screen: Screen) {

    @get:Rule(order = 0)
    val awake = AwakeRule()

    @get:Rule(order = 1)
    val rule = MacrobenchmarkRule()

    @Test
    fun openAndFling() = rule.measureRepeated(
        packageName = APP_PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        iterations = ITERATIONS,
        setupBlock = {
            // Every iteration starts from a fresh feed: an open photo or a scrolled list would be another screen.
            killProcess()
            startActivityAndWait()
            control("All photos")
            screen.before(this)
        }
    ) {
        screen.open(this)
        flingList()
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun screens(): List<Screen> = Screen.entries
    }
}