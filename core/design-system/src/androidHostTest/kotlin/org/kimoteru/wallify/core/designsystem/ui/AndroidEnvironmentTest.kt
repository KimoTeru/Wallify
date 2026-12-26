package org.kimoteru.wallify.core.designsystem.ui

import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberCanUseExpandedLayout
import org.kimoteru.wallify.core.designsystem.ui.locale.ApplyAppLocale
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** What the design system reads from the phone and sets for it. */
@RunWith(RobolectricTestRunner::class)
class AndroidEnvironmentTest {

    private val locale = Locale.getDefault()

    @AfterTest
    fun giveTheLocaleBack() = Locale.setDefault(locale)

    @Test
    @Config(qualifiers = "w411dp-h891dp")
    fun phoneHasNoRoomForTheWideLayout() {
        assertEquals(false, composed { rememberCanUseExpandedLayout() })
    }

    /** A phone on its side is wide, but its narrow side stays the one of a phone. */
    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun phoneOnItsSideIsStillAPhone() {
        assertEquals(false, composed { rememberCanUseExpandedLayout() })
    }

    @Test
    @Config(qualifiers = "w800dp-h1280dp")
    fun tabletHasRoomForTheWideLayout() {
        assertEquals(true, composed { rememberCanUseExpandedLayout() })
    }

    @Test
    fun languageOfTheAppIsTheOneOfDatesAndNumbersToo() {
        composed { ApplyAppLocale(languageTag = "ru") }

        assertEquals("ru", Locale.getDefault().language)
    }
}