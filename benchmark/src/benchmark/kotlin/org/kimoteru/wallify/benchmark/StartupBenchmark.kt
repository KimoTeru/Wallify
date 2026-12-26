package org.kimoteru.wallify.benchmark

import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import org.junit.Rule
import org.junit.Test

/**
 * From the press on the icon to the first frame (`timeToInitialDisplayMs`) and to the first photos of the feed
 * (`timeToFullDisplayMs`, reported by `ReportContentShown`).
 */
class StartupBenchmark {

    @get:Rule(order = 0)
    val awake = AwakeRule()

    @get:Rule(order = 1)
    val rule = MacrobenchmarkRule()

    /** The app is not in the memory of the phone. */
    @Test
    fun cold() = start(StartupMode.COLD)

    /** The process is alive, the screen is made anew. */
    @Test
    fun warm() = start(StartupMode.WARM)

    private fun start(mode: StartupMode) = rule.measureRepeated(
        packageName = APP_PACKAGE,
        metrics = listOf(StartupTimingMetric()),
        iterations = ITERATIONS,
        startupMode = mode,
        setupBlock = {
            // The process of another benchmark may still stand on a screen it has opened: it would come back to it.
            if (iteration == 0) {
                killProcess()
                startActivityAndWait()
            }
            pressHome()
        }
    ) {
        startActivityAndWait()
        control("All photos")
    }
}