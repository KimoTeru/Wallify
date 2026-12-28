package org.kimoteru.wallify.benchmark.functions

import org.junit.AfterClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import org.kimoteru.wallify.benchmark.AwakeRule

/**
 * Walks through the app like its user, with every [Look]. It presses a real phone and the release build, so it finds
 * what a computer cannot: a control under the dock, the keyboard and the back gesture of the system, code thrown away
 * by R8. The data are the sample ones: nothing goes to the network, to the gallery or to the wallpaper of the phone.
 */
@RunWith(Parameterized::class)
internal class EveryFunctionTest(private val look: Look) {

    @get:Rule
    val awake = AwakeRule()

    private val phone = Phone()

    /** The settings outlive a restart, so they are chosen once for all the tests of a [look]. */
    @Before
    fun startWithTheLook() {
        if (chosen != look) {
            phone.forgetEverything()
            phone.startAnew()
            if (look.choices.isNotEmpty()) phone.press(Word.Settings)
            look.choices.forEach { (section, option) -> phone.choose(section, option) }
            if (look.isRussian) phone.chooseRussian()
            chosen = look
        }
        phone.isRussian = look.isRussian
        phone.transitionMillis = look.transitionMillis
        phone.startAnew()
    }

    @Test
    fun everyTabOpensAndTheFeedIsStillThere() {
        listOf(Word.Curated, Word.Collections, Word.Random, Word.Studio, Word.Settings).forEach { tab ->
            phone.press(tab)
            phone.seeNo(Word.PhotoOfTheDay)
        }

        phone.press(Word.AllPhotos)
        phone.see(Word.PhotoOfTheDay)
    }

    @Test
    fun photoIsReadToTheEndAndClosed() {
        phone.press(Word.PhotoOfTheDay)
        phone.reach(Word.AboutThePhoto)
        phone.reach(Word.YourCollections)

        phone.back()
        phone.see(Word.PhotoOfTheDay)
    }

    @Test
    fun photoOfASearchIsOpenedAndTheSearchIsStillThere() {
        phone.type("lake", isSent = true)
        phone.see(Word.Authors)
        phone.press(Word.SearchFilters)
        phone.press(Word.Latest)
        phone.press(Word.Apply)
        phone.seeNo(Word.Apply)

        phone.pressPhoto()
        phone.see(Word.SetAsWallpaper)
        phone.back()

        assertEquals("lake", phone.typedText())
        phone.press(Word.Clear)
        phone.see(Word.PhotoOfTheDay)
    }

    @Test
    fun authorIsFoundThroughThePhoto() {
        phone.press(Word.PhotoOfTheDay)
        phone.press(Word.PhotoByJane)
        phone.see(PROFILE_LINE)

        phone.back()
        phone.see(Word.SetAsWallpaper)
        phone.back()
        phone.see(Word.PhotoOfTheDay)
    }

    @Test
    fun photoGoesToANewCollectionWhichIsRenamedAndDeleted() {
        phone.press(Word.Collections)
        phone.press(Word.NewCollection)
        phone.type("Winter")
        phone.press(Word.Save)
        // The new collection opens by itself.
        phone.see(Word.EditCollection)
        phone.back()

        phone.press(Word.AllPhotos)
        phone.press(Word.PhotoOfTheDay)
        phone.reach(Word.YourCollections)
        phone.reach("Winter").click()
        phone.back()

        phone.press(Word.Collections)
        phone.reach("Winter").click()
        phone.press(Word.EditCollection)
        phone.type("Summer")
        phone.press(Word.Save)
        phone.see("Summer")

        phone.press(Word.DeleteCollection)
        phone.press(Word.DeleteCollection)
        phone.see(Word.NewCollection)
        phone.seeNo("Summer")
    }

    @Test
    fun downloadIsStartedFoundInTheListAndCancelled() {
        phone.press(Word.PhotoOfTheDay)
        phone.press(Word.Download)
        phone.back()

        phone.press(Word.Settings)
        phone.reach(Word.OpenDownloads).click()
        // The newest is the first; other downloads of the demo data stay.
        phone.seePart(Word.InTheQueue)
        phone.press(Word.CancelTheDownload)
        phone.seeNoPart(Word.InTheQueue)

        phone.press(Word.Back)
        phone.see(Word.OpenDownloads)
    }

    @Test
    fun wallpaperIsFramedForBothScreensAndSet() {
        phone.press(Word.PhotoOfTheDay)
        phone.press(Word.SetAsWallpaper)
        listOf(Word.LockScreen, Word.HomeScreen, Word.BothScreens, Word.SameFraming).forEach(phone::press)

        phone.press(Word.Set)

        phone.see(Word.GettingThePhoto)
    }

    @Test
    fun wallpaperIsLeftUnset() {
        phone.press(Word.PhotoOfTheDay)
        phone.press(Word.SetAsWallpaper)
        phone.see(Word.Set)

        phone.back()

        phone.see(Word.SetAsWallpaper)
        phone.seeNo(Word.Set)
    }

    @Test
    fun photoIsSharedThroughTheSystem() {
        phone.press(Word.PhotoOfTheDay)
        phone.press(Word.Share)
        val isSheetOpen = phone.isAppLeft()
        phone.back()

        assertTrue("The sheet of the system did not open", isSheetOpen)
        phone.see(Word.SetAsWallpaper)
    }

    @Test
    fun ownPhotoIsEdited() {
        phone.press(Word.PhotoOfTheDay)
        phone.press(Word.EditPhoto)
        phone.type("A lake")
        phone.press(Word.Save)

        phone.seeNo(Word.Save)
        phone.see(Word.SetAsWallpaper)
    }

    @Test
    fun ownNameIsChanged() {
        phone.press(Word.Studio)
        phone.press(Word.EditProfile)
        phone.type("Janet", index = 1)
        phone.press(Word.Save)

        phone.seeNo(Word.Save)
        phone.see(Word.EditProfile)
    }

    @Test
    fun randomPhotosAreFilteredShuffledAndOpened() {
        phone.press(Word.Random)
        phone.press(Word.Portrait)
        phone.press(Word.Refresh)

        phone.pressPhoto()
        phone.see(Word.SetAsWallpaper)
        phone.back()
        phone.see(Word.Refresh)
    }

    @Test
    fun photoOfATopicIsOpened() {
        phone.press(Word.Curated)
        phone.press("Travel")

        phone.pressPhoto()
        phone.see(Word.SetAsWallpaper)
        phone.back()
        phone.see("Travel")
    }

    @Test
    fun appIsLeftAndFoundWhereItWas() {
        phone.press(Word.PhotoOfTheDay)

        phone.leaveForHome()
        phone.comeBack()

        phone.see(Word.SetAsWallpaper)
        phone.back()
        phone.see(Word.PhotoOfTheDay)
    }

    /** The second press must not open the same photo over itself. */
    @Test
    fun twoQuickPressesOpenOnePhoto() {
        phone.pressTwiceAtOnce(Word.PhotoOfTheDay)
        phone.see(Word.SetAsWallpaper)

        phone.back()

        phone.see(Word.PhotoOfTheDay)
    }

    @Test
    fun userSignsOutAndInAgain() {
        phone.press(Word.Settings)
        phone.press(Word.SignOut)
        phone.press(Word.SignIn)

        phone.see(Word.PhotoOfTheDay)
    }

    companion object {
        private const val PROFILE_LINE = "@jane • Oslo"
        private var chosen: Look? = null

        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun looks(): List<Look> = Look.entries

        /** A measurement after the tests starts from the usual settings. */
        @JvmStatic
        @AfterClass
        fun forgetTheChoices() = Phone().forgetEverything()
    }
}