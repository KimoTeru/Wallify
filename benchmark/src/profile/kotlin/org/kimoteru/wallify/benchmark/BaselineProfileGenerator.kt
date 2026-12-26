package org.kimoteru.wallify.benchmark

import androidx.benchmark.macro.junit4.BaselineProfileRule
import org.junit.Rule
import org.junit.Test

private val SampleCode = listOf(
    "org/kimoteru/wallify/core/testing/",
    "org/kimoteru/wallify/BenchmarkApplication",
    "org/kimoteru/wallify/SamplePhotos"
)

/**
 * Walks through the app and writes down the code it has needed. Android compiles that code when the app is installed
 * (`androidApp/src/release/baselineProfiles`), so the first start and the first scroll of a screen are not slower than
 * the next ones. How to run it: `docs/code/performance.md`.
 */
class BaselineProfileGenerator {

    @get:Rule(order = 0)
    val awake = AwakeRule()

    @get:Rule(order = 1)
    val rule = BaselineProfileRule()

    @Test
    fun startAndEveryScreen() = rule.collect(
        packageName = APP_PACKAGE,
        // One walk takes two minutes, and the second one finds hardly anything new.
        maxIterations = 3,
        stableIterations = 2,
        // The sample data is not in the app of the user.
        filterPredicate = { rule -> SampleCode.none { name -> name in rule } }
    ) {
        Screen.entries.forEach { screen ->
            killProcess()
            startActivityAndWait()
            control("All photos")
            screen.before(this)
            screen.open(this)
            flingList()
        }
    }
}