package org.kimoteru.wallify.core.platform.managers.system

/**
 * What the system gives the app window. The logic puts these flags into the state of the root, so the UI asks for a
 * feature and never for the name of the system. They do not change while the app runs.
 */
interface SystemFeatures {

    /** The system draws the window buttons and the menu bar (macOS); elsewhere on a computer the app does. */
    val hasSystemFrame: Boolean

    /** The commands are pressed with Cmd (macOS), not with Ctrl. */
    val hasCommandKey: Boolean

    /** The system shows the animated mark of the app at the start (Android 12+), so the app does not need its own. */
    val hasSystemSplash: Boolean

    /** How heavy the graphics may be when the user leaves the choice to the app. */
    val deviceTier: DeviceTier
}