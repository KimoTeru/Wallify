package org.kimoteru.wallify.benchmark.functions

import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.kimoteru.wallify.benchmark.AwakeRule

/** Every value of every setting is pressed, is marked after it and is still there when the app starts again. */
class EverySettingTest {

    @get:Rule
    val awake = AwakeRule()

    private val phone = Phone()

    @Before
    fun openTheSettings() {
        phone.forgetEverything()
        phone.startAnew()
        phone.press(Word.Settings)
    }

    @After
    fun forgetTheChoices() = phone.forgetEverything()

    @Test
    fun lookOfTheApp() = chooseEach(
        APPEARANCE to listOf("System", "Day", "Night"),
        // The light graphics have no glass, so they are not the last.
        GRAPHICS to listOf("Light", "Balanced", "Auto", "Full"),
        GLASS to listOf("Liquid Glass", "Frosted")
    )

    @Test
    fun motionAndVibration() = chooseEach(
        ANIMATIONS to listOf("Normal", "Slow", "Off", "Fast"),
        VIBRATION to listOf("Off", "Light", "Normal", "Strong")
    )

    @Test
    fun photos() = chooseEach(
        PHOTO_LAYOUT to listOf("List", "Grid", "Masonry"),
        COLUMNS to listOf("1", "2", "3", "4", "Auto"),
        IN_LISTS to listOf("Low", "High", "Medium"),
        ON_PHOTO_SCREEN to listOf("Low", "Medium", "High"),
        ON_DOWNLOAD to listOf("Low", "Medium", "High", "Original")
    )

    @Test
    fun partsOfTheMotionAreTurnedOff() {
        listOf("Screen transitions", "Cards coming in", "Reaction to a press", "Depth on scroll").forEach { part ->
            phone.reach(part)
            val before = phone.isChosen(part)
            phone.press(part)

            assertTrue("$part did not change", before != phone.isChosen(part))
        }
    }

    @Test
    fun languageIsChangedAtOnceAndBack() {
        phone.chooseRussian()

        phone.press("English")
        phone.isRussian = false
        phone.see(Word.AllPhotos)
    }

    /** The last value of a section stays, and it is looked for after a restart. */
    private fun chooseEach(vararg sections: Pair<String, List<String>>) {
        sections.forEach { (section, options) -> options.forEach { option -> phone.choose(section, option) } }

        phone.startAnew()
        phone.press(Word.Settings)
        sections.forEach { (section, options) -> phone.seeChosen(section, options.last()) }
    }
}