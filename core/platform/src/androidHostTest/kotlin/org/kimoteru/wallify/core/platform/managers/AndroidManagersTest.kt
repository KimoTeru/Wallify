package org.kimoteru.wallify.core.platform.managers

import android.app.Application
import android.content.ClipboardManager as SystemClipboardManager
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.provider.Settings
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import java.util.TimeZone
import kotlin.io.path.createTempFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.runner.RunWith
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchersImpl
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.platform.managers.auth.AndroidAuthBrowser
import org.kimoteru.wallify.core.platform.managers.auth.AuthRedirectBus
import org.kimoteru.wallify.core.platform.managers.clipboard.AndroidClipboardManager
import org.kimoteru.wallify.core.platform.managers.image.AndroidImageCacheManager
import org.kimoteru.wallify.core.platform.managers.image.AndroidPhotoTopReader
import org.kimoteru.wallify.core.platform.managers.intent.AndroidIntentNavigator
import org.kimoteru.wallify.core.platform.managers.share.AndroidShareManager
import org.kimoteru.wallify.core.platform.managers.system.AndroidSystemFeatures
import org.kimoteru.wallify.core.platform.managers.system.DeviceTier
import org.kimoteru.wallify.core.platform.time.AndroidClockFormat
import org.kimoteru.wallify.core.platform.time.AndroidTimeZoneProvider
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
class AndroidManagersTest {

    private val context: Application = RuntimeEnvironment.getApplication()

    @Test
    fun addressIsOpenedByAnotherApp() {
        AndroidIntentNavigator(context).openUrl("https://example.com/lake")

        val started = startedIntent()
        assertEquals(Intent.ACTION_VIEW, started.action)
        assertEquals("https://example.com/lake", started.dataString)
        assertTrue(started.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
    }

    @Test
    fun settingsOfThisAppAreOpened() {
        val navigator = AndroidIntentNavigator(context)

        navigator.openAppSettings()
        val settings = startedIntent()
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, settings.action)
        assertEquals("package:${context.packageName}", settings.dataString)

        navigator.openNotificationSettings()
        val notifications = startedIntent()
        assertEquals(Settings.ACTION_APP_NOTIFICATION_SETTINGS, notifications.action)
        assertEquals(context.packageName, notifications.getStringExtra(Settings.EXTRA_APP_PACKAGE))
    }

    /** `checkActivities` makes the system refuse an address that no app can open, like a phone without a browser. */
    @Test
    fun phoneWithoutABrowserDoesNotStopTheApp() {
        shadowOf(context).checkActivities(true)

        AndroidIntentNavigator(context).openUrl("https://example.com/lake")

        assertNull(shadowOf(context).nextStartedActivity)
    }

    @Test
    fun linkGoesToTheShareSheetWithItsTitle() = runBlocking {
        assertIs<Response.Success<Unit>>(AndroidShareManager(context).shareLink("https://example.com/lake", "A lake"))

        val chooser = startedIntent()
        val link = chooser.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        assertEquals("https://example.com/lake", link?.getStringExtra(Intent.EXTRA_TEXT))
        assertEquals("A lake", link?.getStringExtra(Intent.EXTRA_TITLE))
    }

    /** Since Android 13 the system shows a message of its own, and a second one from the app would be too many. */
    @Test
    fun copyIsConfirmedByTheSystemItself() {
        assertEquals(0, confirmationsOfACopy())
    }

    @Test
    @Config(sdk = [OLD_ANDROID])
    fun copyIsConfirmedByTheAppOnAnOldPhone() {
        assertEquals(1, confirmationsOfACopy())
    }

    @Test
    fun signInWaitsForTheAddressTheBrowserComesBackWith() = runBlocking {
        val bus = AuthRedirectBus()
        val browser = AndroidAuthBrowser(context, bus)

        val answer = async(start = CoroutineStart.UNDISPATCHED) {
            browser.open("https://example.com/authorize") { true }
        }
        assertEquals("https://example.com/authorize", startedIntent().dataString)
        bus.publish("${browser.redirectUri}?code=sample-code")

        assertEquals("${browser.redirectUri}?code=sample-code", answer.await())
        assertNull(bus.pending)
    }

    @Test
    fun foreignAnswerDoesNotEndTheWaiting() = runBlocking {
        val bus = AuthRedirectBus()
        val browser = AndroidAuthBrowser(context, bus)

        val answer = async(start = CoroutineStart.UNDISPATCHED) {
            browser.open("https://example.com/authorize") { url -> url.endsWith("own") }
        }
        bus.publish("${browser.redirectUri}?code=foreign")
        bus.publish("${browser.redirectUri}?code=own")

        assertEquals("${browser.redirectUri}?code=own", answer.await())
    }

    @Test
    fun cancelledSignInDoesNotStopTheNextOneFromHearingItsAnswer() = runBlocking {
        val bus = AuthRedirectBus()
        val browser = AndroidAuthBrowser(context, bus)
        val first = async(start = CoroutineStart.UNDISPATCHED) { browser.open("https://example.com/1") { true } }
        val second = async(start = CoroutineStart.UNDISPATCHED) { browser.open("https://example.com/2") { true } }

        first.cancelAndJoin()
        bus.publish("${browser.redirectUri}?code=second")

        assertEquals("${browser.redirectUri}?code=second", withTimeout(1_000) { second.await() })
    }

    @OptIn(DelicateCoilApi::class)
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test
    fun onlyTheTopOfAPhotoIsRead() = runBlocking {
        val bitmap = Bitmap.createBitmap(512, 256, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.BLUE)
            setPixels(IntArray(512 * 26) { Color.RED }, 0, 512, 0, 0, 512, 26)
        }
        val file = createTempFile("photo", ".png").toFile()
        file.outputStream().use { output -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, output) }
        SingletonImageLoader.setUnsafe(ImageLoader.Builder(context).diskCache(null).build())
        try {
            val reader = AndroidPhotoTopReader(context, AppDispatchersImpl())

            val top = assertNotNull(reader.read("file://${file.path}"))
            assertEquals(256, top.width)
            assertTrue(top.pixels.isNotEmpty() && top.pixels.all { it == Color.RED })
            assertNull(reader.read("file:///no/such/photo.png"))
        } finally {
            SingletonImageLoader.reset()
            file.delete()
        }
    }

    @OptIn(DelicateCoilApi::class)
    @Test
    fun cacheOfPicturesIsCleared() = runBlocking {
        SingletonImageLoader.setUnsafe(ImageLoader.Builder(context).diskCache(null).build())
        try {
            AndroidImageCacheManager(context, AppDispatchersImpl()).clear()

            assertEquals(0L, SingletonImageLoader.get(context).memoryCache?.size)
        } finally {
            SingletonImageLoader.reset()
        }
    }

    @Test
    fun phoneHasNoWindowOfItsOwnAndIsRatedByItsPower() {
        val features = AndroidSystemFeatures(context)

        assertFalse(features.hasSystemFrame)
        assertFalse(features.hasCommandKey)
        assertTrue(features.deviceTier in DeviceTier.entries)
    }

    @Test
    fun animationsRemovedInTheSystemAreSeen() {
        assertTrue(AndroidSystemFeatures(context).hasAnimations)

        listOf(0f to false, 0.5f to true).forEach { (scale, hasAnimations) ->
            Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, scale)

            assertEquals(hasAnimations, AndroidSystemFeatures(context).hasAnimations, "scale $scale")
        }
    }

    @Test
    fun clockFollowsTheSettingsOfThePhone() {
        listOf("12" to false, "24" to true).forEach { (hours, is24Hour) ->
            Settings.System.putString(context.contentResolver, Settings.System.TIME_12_24, hours)

            assertEquals(is24Hour, AndroidClockFormat(context).is24Hour)
        }
    }

    @Test
    fun timeZoneOfThePhoneIsReadAnew() {
        val zone = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("GMT+3"))

            assertEquals(10_800_000L, AndroidTimeZoneProvider().offsetMillis(epochMillis = 0L))
        } finally {
            TimeZone.setDefault(zone)
        }
    }

    private fun confirmationsOfACopy(): Int {
        var confirmations = 0
        AndroidClipboardManager(context).copyText("lake") { confirmations++ }

        val clipboard = context.getSystemService(SystemClipboardManager::class.java)
        assertEquals("lake", clipboard.primaryClip?.getItemAt(0)?.text.toString())

        return confirmations
    }

    private fun startedIntent(): Intent = checkNotNull(shadowOf(context).nextStartedActivity) { "Nothing was opened" }

    private companion object {
        const val OLD_ANDROID = 28
    }
}