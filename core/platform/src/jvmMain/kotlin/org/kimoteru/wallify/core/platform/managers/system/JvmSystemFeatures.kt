package org.kimoteru.wallify.core.platform.managers.system

import org.koin.core.annotation.Singleton

/** What the window of macOS, Windows and Linux gets from the system. */
@Singleton
class JvmSystemFeatures : SystemFeatures {

    /** macOS alone keeps its window frame and uses Cmd. */
    private val isMacOs = System.getProperty("os.name").startsWith("Mac")

    override val hasSystemFrame: Boolean = isMacOs

    override val hasCommandKey: Boolean = isMacOs

    override val hasSystemSplash: Boolean = false

    /** Even an old computer has more power than the panels of the app need. */
    override val deviceTier: DeviceTier = DeviceTier.High
}