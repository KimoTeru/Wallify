package org.kimoteru.wallify.benchmark.functions

import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.kimoteru.wallify.benchmark.APP_PACKAGE

private const val WAIT_MILLIS = 6_000L
private const val POLL_MILLIS = 100L
private const val SWIPE_STEPS = 30
private const val MAX_SWIPES = 16

/** The phone in the hand of a test: it is pressed, typed on and scrolled like by a finger. */
internal class Phone {

    private val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    var isRussian = false

    /** A press during a transition would reach the screen that leaves; slow animations need more. */
    var transitionMillis = 600L

    private val Word.text get() = if (isRussian) russian else english

    fun forgetEverything() {
        device.executeShellCommand("pm clear $APP_PACKAGE")
        isRussian = false
    }

    fun startAnew() {
        device.executeShellCommand("am force-stop $APP_PACKAGE")
        comeBack()
        see(Word.PhotoOfTheDay)
        settle()
    }

    /** Like a press on the icon: an app that is still there shows the screen it was left on. */
    fun comeBack() {
        device.executeShellCommand("am start -W -n $APP_PACKAGE/org.kimoteru.wallify.MainActivity")
        settle()
    }

    fun leaveForHome() {
        device.pressHome()
        SystemClock.sleep(1_000)
    }

    fun back() {
        device.pressBack()
        settle()
    }

    fun see(word: Word) = see(word.text)

    fun see(name: String): UiObject2 = waitFor { find(name) } ?: throw AssertionError("No \"$name\" on ${screen()}")

    fun seeNo(word: Word) = seeNo(word.text)

    fun seeNo(name: String) {
        waitFor { if (find(name) == null) true else null } ?: throw AssertionError("\"$name\" is still on ${screen()}")
    }

    /** The word is only a part of a line. */
    fun seePart(word: Word) {
        waitFor { find(By.textContains(word.text)) } ?: throw AssertionError("No \"${word.text}\" on ${screen()}")
    }

    fun seeNoPart(word: Word) {
        waitFor { if (find(By.textContains(word.text)) == null) true else null }
            ?: throw AssertionError("\"${word.text}\" is still on ${screen()}")
    }

    fun press(word: Word) = press(word.text)

    fun press(name: String) {
        see(name).click()
        settle()
    }

    fun pressTwiceAtOnce(word: Word) {
        val place = see(word).visibleCenter
        repeat(2) { device.click(place.x, place.y) }
        settle()
    }

    /** Any photo of the grid that is not under the bars. */
    fun pressPhoto() {
        val photo = waitFor {
            device.findObjects(By.desc(AUTHOR)).firstOrNull { it.visibleCenter.y in clearOfBars() }
        }
        (photo ?: throw AssertionError("No photo to press on ${screen()}")).click()
        settle()
    }

    /** Fills the field number [index]; with [isSent] the keyboard sends it. */
    fun type(text: String, index: Int = 0, isSent: Boolean = false) {
        val fields = waitFor { device.findObjects(By.clazz(TEXT_FIELD)).takeIf { it.size > index } }
            ?: throw AssertionError("No field to type into on ${screen()}")
        if (isSent) fields[index].click()
        device.findObjects(By.clazz(TEXT_FIELD))[index].text = text
        settle()
        if (isSent) {
            device.pressEnter()
            settle()
        }
    }

    fun typedText(): String = device.findObject(By.clazz(TEXT_FIELD))?.text.orEmpty()

    fun reach(word: Word): UiObject2 = reach(word.text)

    /** Scrolls down until [name] is on screen and clear of the dock. */
    fun reach(name: String): UiObject2 {
        repeat(MAX_SWIPES) {
            find(name)?.takeIf { it.visibleCenter.y in clearOfBars() }?.let { return it }
            swipeUp()
        }
        throw AssertionError("No \"$name\" down ${screen()}")
    }

    /** Chooses [option] in the [section] of the settings: other sections have options of the same name. */
    fun choose(section: String, option: String) {
        optionUnder(sectionTitle(section), option).click()
        settle()
        seeChosen(section, option)
    }

    /** The whole screen changes its language with the press, the title of the section too. */
    fun chooseRussian() {
        optionUnder(sectionTitle(LANGUAGE), "Русский").click()
        isRussian = true
        settle()
        see(Word.AllPhotos)
    }

    fun seeChosen(section: String, option: String) {
        val title = sectionTitle(section)
        waitFor { if (isChosen(optionUnder(title, option))) true else null }
            ?: throw AssertionError("\"$option\" of $section is not chosen")
    }

    /** The options are under the title, so it goes to the upper half of the screen. */
    private fun sectionTitle(section: String): UiObject2 {
        reach(section)
        repeat(2) { if (see(section).visibleCenter.y > device.displayHeight / 2) swipeUp() }

        return see(section)
    }

    fun isChosen(name: String): Boolean = isChosen(see(name))

    /** The app gives way to a window of the system. */
    fun isAppLeft(): Boolean = waitFor { if (find(By.pkg(APP_PACKAGE).depth(0)) == null) true else null } == true

    private fun optionUnder(title: UiObject2, option: String): UiObject2 {
        val bottom = title.visibleBounds.bottom

        return waitFor {
            device.findObjects(By.text(option))
                .filter { it.visibleBounds.top >= bottom }
                .minByOrNull { it.visibleBounds.top }
        } ?: throw AssertionError("No \"$option\" under ${title.text} on ${screen()}")
    }

    /** The mark is on the control, and the text is inside it. */
    private fun isChosen(text: UiObject2): Boolean =
        generateSequence(text) { it.parent }.take(3).any { it.isSelected || it.isChecked }

    private fun find(name: String): UiObject2? = find(By.desc(name)) ?: find(By.text(name))

    private fun find(selector: BySelector): UiObject2? = device.wait(Until.findObject(selector), 0)

    private fun <T : Any> waitFor(look: () -> T?): T? {
        val end = SystemClock.uptimeMillis() + WAIT_MILLIS
        while (SystemClock.uptimeMillis() < end) {
            look()?.let { return it }
            SystemClock.sleep(POLL_MILLIS)
        }
        return look()
    }

    private fun clearOfBars(): IntRange = device.displayHeight / 10..device.displayHeight * 4 / 5

    private fun swipeUp() {
        val middle = device.displayWidth / 2
        device.swipe(middle, device.displayHeight * 3 / 5, middle, device.displayHeight * 3 / 10, SWIPE_STEPS)
        settle()
    }

    private fun settle() {
        device.waitForIdle()
        SystemClock.sleep(transitionMillis)
    }

    /** What a failure tells: the names of everything the user would see. */
    private fun screen(): String = device.findObjects(By.pkg(APP_PACKAGE))
        .mapNotNull { runCatching { it.contentDescription ?: it.text }.getOrNull() }
        .filter { it.isNotBlank() }
        .distinct()
        .take(40)
        .joinToString(prefix = "the screen with [", postfix = "]")

    private companion object {
        const val AUTHOR = "Jane Example"
        const val TEXT_FIELD = "android.widget.EditText"
    }
}