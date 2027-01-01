package org.kimoteru.wallify.core.platform.managers.system

import org.koin.core.annotation.Singleton

@Singleton
class JvmSystemFeatures : SystemFeatures {

    private val isMacOs = System.getProperty("os.name").startsWith("Mac")

    override val hasSystemFrame: Boolean = isMacOs

    override val hasCommandKey: Boolean = isMacOs

    /** Even an old computer has more power than the panels of the app need. */
    override val deviceTier: DeviceTier = DeviceTier.High

    /** Java does not tell whether the system reduces the motion. */
    override val hasAnimations: Boolean = true
}