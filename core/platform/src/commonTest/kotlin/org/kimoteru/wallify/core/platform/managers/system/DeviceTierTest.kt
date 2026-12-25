package org.kimoteru.wallify.core.platform.managers.system

import kotlin.test.Test
import kotlin.test.assertEquals

class DeviceTierTest {

    private val flagship = DeviceSpecs(
        performanceClass = 0,
        isLowRam = false,
        memoryBytes = gibibytes(11.2),
        cores = 8,
        maxFrequencyKhz = 3_300_000L
    )

    @Test
    fun fastPhoneWithoutACertificateIsHigh() = assertEquals(DeviceTier.High, flagship.tier())

    @Test
    fun certifiedPhoneIsHighWhateverItHides() {
        val specs = flagship.copy(performanceClass = 33, memoryBytes = gibibytes(5.5), maxFrequencyKhz = null)

        assertEquals(DeviceTier.High, specs.tier())
    }

    @Test
    fun oneWeakPartMakesThePhoneLow() {
        listOf(
            flagship.copy(isLowRam = true),
            flagship.copy(memoryBytes = gibibytes(3.7)),
            flagship.copy(cores = 4),
            flagship.copy(maxFrequencyKhz = 2_000_000L)
        ).forEach { specs -> assertEquals(DeviceTier.Low, specs.tier(), "$specs") }
    }

    @Test
    fun phoneInBetweenIsMid() {
        listOf(
            flagship.copy(memoryBytes = gibibytes(5.6)),
            flagship.copy(maxFrequencyKhz = 2_400_000L),
            flagship.copy(maxFrequencyKhz = null)
        ).forEach { specs -> assertEquals(DeviceTier.Mid, specs.tier(), "$specs") }
    }

    private fun gibibytes(count: Double): Long = (count * 1024 * 1024 * 1024).toLong()
}