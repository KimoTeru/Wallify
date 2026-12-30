package org.kimoteru.wallify.core.platform.managers

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import java.awt.Desktop
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.ServerSocket
import java.net.URI
import java.util.Locale
import java.util.TimeZone
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchersImpl
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.platform.PlatformModule
import org.kimoteru.wallify.core.platform.managers.auth.JvmAuthBrowser
import org.kimoteru.wallify.core.platform.managers.auth.ReturnAddressBusyException
import org.kimoteru.wallify.core.platform.managers.files.JvmPhotoFileStore
import org.kimoteru.wallify.core.platform.managers.image.JvmImageCacheManager
import org.kimoteru.wallify.core.platform.managers.intent.JvmIntentNavigator
import org.kimoteru.wallify.core.platform.managers.system.DeviceTier
import org.kimoteru.wallify.core.platform.managers.system.JvmSystemFeatures
import org.kimoteru.wallify.core.platform.time.JvmClockFormat
import org.kimoteru.wallify.core.platform.time.JvmTimeZoneProvider
import org.kimoteru.wallify.core.platform.time.SystemTimeProvider

/** The desktop is never really touched here: no browser, no window, no clipboard and no wallpaper of the user. */
class DesktopManagersTest {

    private val dispatchers = AppDispatchersImpl()
    private val noDesktop: Lazy<Desktop> = lazy { error("The system has no desktop support") }

    @Test
    fun signInGetsTheAddressTheBrowserComesBackWith() = runBlocking {
        val browser = JvmAuthBrowser(dispatchers, noDesktop)
        val address = "${browser.redirectUri}?code=sample-code"
        var page = ""

        val redirect = browser.awaitRedirect(isAnswer = { true }) {
            thread { page = URI(address).toURL().readText() }.join()
        }

        assertEquals(address, redirect)
        assertTrue("return to Wallify" in page)
    }

    @Test
    fun foreignAnswerGetsNoPageAndTheWaitGoesOn() = runBlocking {
        val browser = JvmAuthBrowser(dispatchers, noDesktop)
        val own = "${browser.redirectUri}?code=own"
        var foreignStatus = 0

        val redirect = browser.awaitRedirect(isAnswer = { it == own }) {
            thread {
                val foreign = URI("${browser.redirectUri}?code=foreign").toURL().openConnection()
                foreignStatus = (foreign as HttpURLConnection).responseCode
                URI(own).toURL().readText()
            }.join()
        }

        assertEquals(404, foreignStatus)
        assertEquals(own, redirect)
    }

    @Test
    fun takenPortFailsTheSignInWithAnErrorOfItsOwn() {
        val browser = JvmAuthBrowser(dispatchers, noDesktop)

        ServerSocket(38721, 1, InetAddress.getByName("127.0.0.1")).use {
            assertFailsWith<ReturnAddressBusyException> {
                runBlocking { browser.awaitRedirect(isAnswer = { true }) {} }
            }
        }
        assertEquals("http://127.0.0.1:38721/oauth/callback", browser.redirectUri)
    }

    @Test
    fun signInFailsWithoutABrowser() {
        assertFailsWith<IllegalStateException> {
            runBlocking { JvmAuthBrowser(dispatchers, noDesktop).open("https://example.com/authorize") { true } }
        }
    }

    @Test
    fun addressThatCannotBeOpenedDoesNotStopTheApp() {
        val navigator = JvmIntentNavigator(noDesktop)

        navigator.openUrl("https://example.com")
        navigator.openAppSettings()
        navigator.openNotificationSettings()
    }

    @Test
    fun savedFileThatCannotBeOpenedIsAnError() = runBlocking<Unit> {
        val store = JvmPhotoFileStore(noDesktop, dispatchers)

        assertIs<Response.Error>(store.open("lake.jpg"))
        assertFalse(store.exists("there is no such file.jpg"))
        assertTrue(store.canReveal)
    }

    @OptIn(DelicateCoilApi::class)
    @Test
    fun cacheOfPicturesIsCleared() = runBlocking {
        SingletonImageLoader.setUnsafe(ImageLoader.Builder(PlatformContext.INSTANCE).diskCache(null).build())
        try {
            JvmImageCacheManager(dispatchers).clear()

            assertEquals(0L, SingletonImageLoader.get(PlatformContext.INSTANCE).memoryCache?.size)
        } finally {
            SingletonImageLoader.reset()
        }
    }

    @Test
    fun desktopDrawsItsOwnSplashAndIsNeverWeak() {
        val features = JvmSystemFeatures()

        assertFalse(features.hasSystemSplash)
        assertEquals(DeviceTier.High, features.deviceTier)
        assertEquals(features.hasSystemFrame, features.hasCommandKey)
    }

    @Test
    fun clockFollowsTheCountryAndTheTimeZone() {
        val locale = Locale.getDefault(Locale.Category.FORMAT)
        val zone = TimeZone.getDefault()
        try {
            Locale.setDefault(Locale.Category.FORMAT, Locale.US)
            assertFalse(JvmClockFormat().is24Hour)
            Locale.setDefault(Locale.Category.FORMAT, Locale.GERMANY)
            assertTrue(JvmClockFormat().is24Hour)

            TimeZone.setDefault(TimeZone.getTimeZone("GMT+3"))
            assertEquals(10_800_000L, JvmTimeZoneProvider().offsetMillis(epochMillis = 0L))
        } finally {
            Locale.setDefault(Locale.Category.FORMAT, locale)
            TimeZone.setDefault(zone)
        }
    }

    @Test
    fun timeOfTheSystemGoesForward() {
        val before = System.currentTimeMillis()

        assertTrue(SystemTimeProvider().nowEpochMillis() >= before)
    }

    @Test
    fun appHasItsDispatchersAndItsScope() {
        val module = PlatformModule()

        assertNotNull(module.coroutineScope(module.appDispatchers()).coroutineContext)
    }
}