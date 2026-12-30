package org.kimoteru.wallify.benchmark

import android.os.SystemClock
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until

/** The application id of the measured build. */
internal const val APP_PACKAGE = "org.kimoteru.wallify.measured"

/** Runs of every measurement: one run is too noisy. */
internal const val ITERATIONS = 5

/** The longest wait for a control to appear on a slow phone. */
private const val WAIT_MILLIS = 10_000L

/** A screen slides in for about this long; until then a press would reach the one that leaves. */
private const val TRANSITION_MILLIS = 600L

/** A step of a swipe takes 5 ms: a quick movement of a finger, and the list goes on by itself after it. */
private const val SWIPE_STEPS = 20

/** The list slows down for about this long after the finger. */
private const val FLING_MILLIS = 1_200L

/** The control named [name] by its text or, for an icon and a photo, by its description. */
internal fun MacrobenchmarkScope.control(name: String): UiObject2 =
    find(By.desc(name)) ?: find(By.text(name), waitMillis = WAIT_MILLIS) ?: error("There is no \"$name\" on screen")

/** Presses the control [name] and waits until the screen it opens has slid in. */
internal fun MacrobenchmarkScope.press(name: String) {
    control(name).click()
    device.waitForIdle()
    SystemClock.sleep(TRANSITION_MILLIS)
}

/**
 * Down twice and back up: new cards come in on the way down, the known ones on the way back. The finger goes over the
 * lower half of the screen, where every screen has its list. `UiObject2.fling` is not for this app: it waits five
 * seconds for an event that Compose does not send.
 */
internal fun MacrobenchmarkScope.flingList() {
    find(By.scrollable(true), waitMillis = WAIT_MILLIS) ?: error("Nothing scrolls on this screen")

    val middle = device.displayWidth / 2
    val low = device.displayHeight * 3 / 4
    val high = device.displayHeight / 3

    listOf(low to high, low to high, high to low).forEach { (from, to) ->
        device.swipe(middle, from, middle, to, SWIPE_STEPS)
        device.waitForIdle()
        SystemClock.sleep(FLING_MILLIS)
    }
}

/** The first element [selector] matches within [waitMillis], `null` if there is none. */
private fun MacrobenchmarkScope.find(selector: BySelector, waitMillis: Long = 0): UiObject2? =
    device.wait(Until.findObject(selector), waitMillis)