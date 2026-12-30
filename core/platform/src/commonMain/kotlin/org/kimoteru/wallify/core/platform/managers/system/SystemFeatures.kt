package org.kimoteru.wallify.core.platform.managers.system

/**
 * The logic puts these flags into the state of the root, so the UI asks for a feature and never for the name of the
 * system. They do not change while the app runs.
 */
interface SystemFeatures {

    /** The system draws the window buttons and the menu bar (macOS); elsewhere on a computer the app does. */
    val hasSystemFrame: Boolean

    val hasCommandKey: Boolean

    /** The system shows the animated mark of the app at the start (Android 12+), so the app does not need its own. */
    val hasSystemSplash: Boolean

    val deviceTier: DeviceTier
}