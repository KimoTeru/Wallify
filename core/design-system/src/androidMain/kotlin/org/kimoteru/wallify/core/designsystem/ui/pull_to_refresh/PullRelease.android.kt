package org.kimoteru.wallify.core.designsystem.ui.pull_to_refresh

/** Android reports the end of a touch, so a pause does not release the pull. */
internal actual val isPullReleasedOnIdle: Boolean = false