package org.kimoteru.wallify.core.testing.ui

/**
 * The app drops a second press that comes too soon after the first (`debouncedClickable`). A test calls this before a
 * press instead of waiting: a wait before every press was a third of the time of the screen tests. The field is private
 * on purpose, the app has no reason to touch it; a renamed one fails here at once.
 */
fun forgetLastPress() {
    Class.forName("org.kimoteru.wallify.core.designsystem.ui.click.ClickDebounce")
        .getDeclaredField("lastEventTimeMs")
        .apply { isAccessible = true }
        .setLong(null, 0L)
}