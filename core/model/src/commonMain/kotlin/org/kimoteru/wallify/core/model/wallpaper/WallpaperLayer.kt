package org.kimoteru.wallify.core.model.wallpaper

/**
 * Opacity of a layer along its fade, at even steps. It starts and ends so slowly that neither end is seen, and between
 * the steps goes a straight line: with only a few of them the bends are seen as bands.
 */
val WALLPAPER_FADE_CURVE = listOf(0f, 0.016f, 0.104f, 0.276f, 0.5f, 0.724f, 0.896f, 0.984f, 1f)

/** How deep an edge of the photo melts, of the shorter side of the screen. */
private const val MELT_SHARE = 0.3f

/** The edges, one or two, never take more of the photo than this: the rest of it stays sharp. */
private const val MAX_MELTED_SHARE = 0.5f

/** How far from the photo its extension has turned into the even fill, of the shorter side of the screen. */
private const val FILL_DISTANCE = 0.35f

/**
 * The strip of the photo that goes on past its edge, of its side. Narrow, so nothing in the photo is seen twice, and
 * not one row of pixels, which would be drawn out into lines.
 */
private const val EDGE_STRIP = 0.03f

/** A gap narrower than this share of the screen is an error of rounding. */
private const val MIN_GAP = 0.001f

/**
 * What a screen with a framed photo is drawn from, the farthest first. Every layer melts into the one under it
 * ([fades]), and all of them are blurred, but for the photo: [blurShare] is the radius, of the width of the screen.
 */
enum class WallpaperLayer(val blurShare: Float) {

    /** The colors of the edge, blurred until they are almost one. */
    Fill(blurShare = 1f),

    /** The photo and, past its edges, what they are drawn out into. */
    Extension(blurShare = 0.2f),

    /** The chosen part of the photo itself, sharp. */
    Photo(blurShare = 0f)
}

/**
 * A layer is whole at [to] and transparent at [from] and further on. Both are shares of the width of the screen, or of
 * its height when the fade [isVertical].
 */
data class WallpaperFade(val isVertical: Boolean, val from: Float, val to: Float)

/** The part [from]…[to] of a side of the screen shows the part [photoFrom]…[photoTo] of the photo, or turned over. */
data class PhotoBand(val from: Float, val to: Float, val photoFrom: Float, val photoTo: Float)

/** The fades of [layer] on a screen of [screenRatio] (width / height). Without a gap there are none. */
fun WallpaperCrop.fades(layer: WallpaperLayer, screenRatio: Float): List<WallpaperFade> {
    val shorterSide = minOf(screenRatio, 1f)

    return fadesOf(layer, start = left, end = right, unit = shorterSide / screenRatio, isVertical = false) +
        fadesOf(layer, start = top, end = bottom, unit = shorterSide, isVertical = true)
}

/** The vertical stripes [layer] is drawn from, left to right. */
fun WallpaperCrop.columns(layer: WallpaperLayer): List<PhotoBand> = bandsOf(layer, start = left, end = right)

/** The horizontal stripes [layer] is drawn from, top to bottom. */
fun WallpaperCrop.rows(layer: WallpaperLayer): List<PhotoBand> = bandsOf(layer, start = top, end = bottom)

/** The fades of [layer] along one side; [unit] is the shorter side of the screen in shares of this one. */
private fun fadesOf(
    layer: WallpaperLayer,
    start: Float,
    end: Float,
    unit: Float,
    isVertical: Boolean
): List<WallpaperFade> {
    val first = -start / (end - start)
    val last = (1f - start) / (end - start)
    val gaps = listOf(first to 1f, last to -1f).filter { (edge, inwards) -> gapOf(edge, inwards) > MIN_GAP }

    return when (layer) {
        WallpaperLayer.Fill -> emptyList()

        WallpaperLayer.Extension -> gaps.map { (edge, inwards) ->
            WallpaperFade(isVertical, from = edge - inwards * FILL_DISTANCE * unit, to = edge)
        }

        // Never deeper than the gap is wide: the fade grows with it and does not jump out when one opens.
        WallpaperLayer.Photo -> gaps.map { (edge, inwards) ->
            val most = (last - first) * MAX_MELTED_SHARE / gaps.size
            val depth = minOf(MELT_SHARE * unit, most, gapOf(edge, inwards))
            WallpaperFade(isVertical, from = edge, to = edge + inwards * depth)
        }
    }
}

/** How much of the screen is empty before the first edge of the photo or, [inwards] of −1, after the last one. */
private fun gapOf(edge: Float, inwards: Float): Float = if (inwards > 0f) edge else 1f - edge

/** The stripes along one side, where the photo takes the part [start]…[end] of the screen or goes past it. */
private fun bandsOf(layer: WallpaperLayer, start: Float, end: Float): List<PhotoBand> {
    val first = -start / (end - start)
    val last = (1f - start) / (end - start)
    val hasStart = first > MIN_GAP
    val hasEnd = last < 1f - MIN_GAP

    val hasGap = hasStart || hasEnd
    val isEdgeFill = layer == WallpaperLayer.Fill && hasGap

    return if (isEdgeFill) {
        // The fill has nothing of the middle of the photo: so wide a blur would mix it into the colors of the edge.
        val middle = when {
            !hasStart -> 0f
            !hasEnd -> 1f
            else -> (first + last) / 2
        }
        listOfNotNull(
            startBand(to = middle).takeIf { hasStart },
            endBand(from = middle).takeIf { hasEnd }
        )
    } else {
        val photo = PhotoBand(
            from = if (hasStart) first else 0f,
            to = if (hasEnd) last else 1f,
            photoFrom = if (hasStart) 0f else start,
            photoTo = if (hasEnd) 1f else end
        )
        listOfNotNull(startBand(to = first).takeIf { hasStart }, photo, endBand(from = last).takeIf { hasEnd })
    }
}

/** The edge of the photo drawn out, turned over, from the start of the side up to [to]. */
private fun startBand(to: Float) = PhotoBand(from = 0f, to = to, photoFrom = EDGE_STRIP, photoTo = 0f)

/** The edge of the photo drawn out, turned over, from [from] to the end of the side. */
private fun endBand(from: Float) = PhotoBand(from = from, to = 1f, photoFrom = 1f, photoTo = 1f - EDGE_STRIP)