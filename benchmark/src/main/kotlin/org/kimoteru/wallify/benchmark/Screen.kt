package org.kimoteru.wallify.benchmark

import androidx.benchmark.macro.MacrobenchmarkScope

/** The way to a screen from the feed: [before] prepares it, [open] is the press that opens the screen itself. */
enum class Screen(
    internal val before: MacrobenchmarkScope.() -> Unit = {},
    internal val open: MacrobenchmarkScope.() -> Unit
) {
    Feed(before = { press("Curated") }, open = { press("All photos") }),
    Topics(open = { press("Curated") }),
    Collections(open = { press("Collections") }),
    Collection(before = { press("Collections") }, open = { press("Sea") }),
    Random(open = { press("Random") }),
    Profile(open = { press("Studio") }),
    Settings(open = { press("Settings") }),
    // Not a card of the feed: the first one on a phone is under the dock, and the press opened a tab instead.
    Photo(open = { press("Photo of the day") })
}