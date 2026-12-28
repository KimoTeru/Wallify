package org.kimoteru.wallify.core.designsystem.ui.haptic

import android.media.AudioAttributes
import android.os.VibrationAttributes
import android.os.Vibrator
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import org.junit.runner.RunWith
import org.kimoteru.wallify.core.designsystem.ui.composed
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** What the motor of the phone is told: the newest Android unless a test names another. */
@RunWith(RobolectricTestRunner::class)
class AndroidHapticPlayerTest {

    private val vibrator = shadowOf(RuntimeEnvironment.getApplication().getSystemService(Vibrator::class.java))

    @Test
    fun phoneWithoutAMotorHasNoPlayer() {
        vibrator.setHasVibrator(false)

        assertNull(composed { rememberHapticPlayer() })
    }

    @Test
    fun motorWithForceKeepsTheLengthOfThePushes() {
        play(Haptic.Success, strength = 1f, hasForce = true)

        assertContentEquals(longArrayOf(0L, 14L, 80L, 28L), vibrator.pattern)
    }

    /** Such a motor has one force only, so a stronger push is a longer one. */
    @Test
    fun motorWithoutForcePushesLongerInstead() {
        play(Haptic.Success, strength = 1f, hasForce = false)

        assertContentEquals(longArrayOf(0L, 28L, 80L, 56L), vibrator.pattern)
    }

    @Test
    fun vibrationIsPlayedOnce() {
        play(Haptic.Failure, strength = 0.5f, hasForce = true)

        assertEquals(-1, vibrator.repeat)
    }

    /** The system then silences it together with the vibration of touches. */
    @Test
    fun systemKnowsItIsAnAnswerToATouch() {
        play(Haptic.Press, strength = 1f, hasForce = true)

        val attributes = vibrator.vibrationAttributesFromLastVibration as VibrationAttributes
        assertEquals(VibrationAttributes.USAGE_TOUCH, attributes.usage)
    }

    @Test
    @Config(sdk = [ANDROID_12, ANDROID_9, ANDROID_7])
    fun olderAndroidVibratesToo() {
        play(Haptic.Threshold, strength = 1f, hasForce = false)

        assertContentEquals(longArrayOf(0L, 40L), vibrator.pattern)
    }

    @Test
    @Config(sdk = [ANDROID_9])
    fun olderAndroidKnowsATouchByItsSound() {
        play(Haptic.Threshold, strength = 1f, hasForce = false)

        assertEquals(
            AudioAttributes.USAGE_ASSISTANCE_SONIFICATION,
            vibrator.audioAttributesFromLastVibration?.usage
        )
    }

    private fun play(haptic: Haptic, strength: Float, hasForce: Boolean) {
        vibrator.setHasVibrator(true)
        vibrator.setHasAmplitudeControl(hasForce)

        assertNotNull(composed { rememberHapticPlayer() }).play(haptic, strength)
    }

    private companion object {
        const val ANDROID_12 = 32
        const val ANDROID_9 = 28
        const val ANDROID_7 = 24
    }
}