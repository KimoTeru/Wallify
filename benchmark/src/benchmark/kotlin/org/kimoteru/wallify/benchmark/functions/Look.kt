package org.kimoteru.wallify.benchmark.functions

/**
 * Settings the functions are walked through with. All combinations would take days, so every value of every setting is
 * in one of these sets, and the ones that meet in life are together: a slow phone without effects, everything at its
 * fullest.
 */
internal enum class Look(
    val choices: List<Pair<String, String>>,
    val isRussian: Boolean = false,
    val transitionMillis: Long = 600L
) {
    Usual(choices = emptyList()),

    SlowPhoneAtNight(
        choices = listOf(
            APPEARANCE to "Night",
            GRAPHICS to "Light",
            ANIMATIONS to "Off",
            // No glass to choose: the light graphics have none.
            VIBRATION to "Off",
            PHOTO_LAYOUT to "Grid",
            COLUMNS to "1",
            IN_LISTS to "Low",
            ON_PHOTO_SCREEN to "Low"
        ),
        transitionMillis = 300L
    ),

    EverythingAtItsFullest(
        choices = listOf(
            APPEARANCE to "Day",
            GRAPHICS to "Full",
            ANIMATIONS to "Slow",
            VIBRATION to "Strong",
            GLASS to "Liquid Glass",
            PHOTO_LAYOUT to "List",
            IN_LISTS to "High",
            ON_PHOTO_SCREEN to "High"
        ),
        transitionMillis = 1_200L
    ),

    FastWithManyColumns(
        choices = listOf(
            APPEARANCE to "Night",
            GRAPHICS to "Balanced",
            ANIMATIONS to "Fast",
            VIBRATION to "Light",
            PHOTO_LAYOUT to "Masonry",
            COLUMNS to "4"
        )
    ),

    MatteInRussian(choices = listOf(GLASS to "Frosted"), isRussian = true)
}

internal const val APPEARANCE = "APPEARANCE"
internal const val GRAPHICS = "GRAPHICS"
internal const val ANIMATIONS = "ANIMATIONS"
internal const val VIBRATION = "VIBRATION"
internal const val GLASS = "GLASS"
internal const val LANGUAGE = "LANGUAGE"
internal const val PHOTO_LAYOUT = "PHOTO LAYOUT"
internal const val COLUMNS = "COLUMNS"
internal const val IN_LISTS = "IN LISTS"
internal const val ON_PHOTO_SCREEN = "PHOTO SCREEN"
internal const val ON_DOWNLOAD = "DOWNLOAD"