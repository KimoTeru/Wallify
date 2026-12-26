package org.kimoteru.wallify.benchmark

import androidx.benchmark.macro.junit4.BaselineProfileRule
import org.junit.Rule
import org.junit.Test

/**
 * Walks through the app and writes down the code it has needed. Android compiles that code when the app is installed
 * (`androidApp/src/main/baseline-prof.txt`), so the first start and the first scroll of a screen are not slower than
 * the next ones. How to run it: `docs/code/performance.md`.
 */
class BaselineProfileGenerator {

    @get:Rule(order = 0)
    val awake = AwakeRule()

    @get:Rule(order = 1)
    val rule = BaselineProfileRule()

    @Test
    fun startAndEveryScreen() = rule.collect(packageName = APP_PACKAGE) {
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