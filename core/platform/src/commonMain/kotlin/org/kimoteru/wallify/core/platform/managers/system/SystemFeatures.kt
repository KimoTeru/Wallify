package org.kimoteru.wallify.core.platform.managers.system

/**
 * The logic puts these flags into the state of the root, so the UI asks for a feature and never for the name of the
 * system. They are read once and do not change while the app runs.
 */
interface SystemFeatures {

    /** The system draws the window buttons and the menu bar (macOS); elsewhere on a computer the app does. */
    val hasSystemFrame: Boolean

    val hasCommandKey: Boolean

    val deviceTier: DeviceTier

    /** `false` when the user has removed the animations in the settings of the system. */
    val hasAnimations: Boolean
}