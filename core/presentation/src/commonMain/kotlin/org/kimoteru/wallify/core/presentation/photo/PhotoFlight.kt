package org.kimoteru.wallify.core.presentation.photo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp
import org.kimoteru.wallify.core.designsystem.theme.AppTheme

/** Share of the flight next to the list in which the photo and its card, the same picture, take turns. */
private const val LANDING_SHARE = 0.08f

/** From this share of the flight on, what lies around the photo comes in. */
private const val AROUND_START = 0.4f

/**
 * The way of a photo from its card in a list to its own screen and back. The card says where it stands when it is
 * pressed ([rememberPhotoFlightStart]), the screen draws its photo there first and moves it to its place
 * ([photoFlight]). The whole list grows with its card, and the cards around it go out of the window
 * ([growListAroundCard]). Only the layers of the photo and of the list change on a frame. The shared elements of
 * Compose would do the same by laying out both screens twice on every pass, the scrolling list included, so they are
 * not used.
 *
 * [card] is also what the screen shows while the photo itself is read from the database.
 */
@Stable
class PhotoFlight {

    /** The card the last flight started from. */
    var card by mutableStateOf<PhotoCardUi?>(null)
        private set

    /** Where that card stood in the window. */
    private var start = Rect.Zero

    /** How far the picture was moved inside the card. */
    private var pictureShift = Offset.Zero

    /** Where the whole photo stands on its own screen: what does not fit goes past the edges of the window. */
    internal var place = Rect.Zero

    /** Size of the window at the press. */
    private var window = IntSize.Zero

    /** The card of the photo [photoId] was pressed last, and in a window of the same size: it is where it was. */
    fun hasStart(photoId: String, window: IntSize): Boolean =
        card?.id == photoId && !start.isEmpty && window == this.window

    /** Keeps where the pressed card stands, for the flight out of it. */
    fun begin(card: PhotoCardUi, start: Rect, window: IntSize, pictureShift: Offset = Offset.Zero) {
        this.card = card
        this.start = start
        this.window = window
        this.pictureShift = pictureShift
    }

    /**
     * Where the photo that belongs at [place] is drawn at [progress]. The picture and the part of it that is seen
     * change apart: the card may show more of the photo than the screen does, or less. The screen lays the photo out
     * whole, so the first frame of the flight is exactly the picture of the card.
     */
    internal fun at(progress: Float, place: Rect): Position {
        val startScale = maxOf(start.width / place.width, start.height / place.height)
        val scale = lerp(startScale, 1f, progress)

        return Position(
            scale = scale,
            shift = lerp(start.center + pictureShift - place.center, Offset.Zero, progress),
            visible = seenSize(progress, place) / scale,
            visibleShift = (Offset.Zero - lerp(pictureShift, Offset.Zero, progress)) / scale
        )
    }

    /**
     * How the list is drawn at [progress]: the pressed card stays right under the photo. It never sticks out from
     * behind it, so with other proportions the photo covers a bit of the neighbours instead.
     */
    internal fun listAt(progress: Float): ListPosition {
        val seen = seenSize(progress, place)

        return ListPosition(
            pivot = start.center,
            scale = minOf(seen.width / start.width, seen.height / start.height).coerceAtLeast(1f),
            shift = lerp(Offset.Zero, place.center - start.center, progress)
        )
    }

    /** From the card to what the window shows of the photo. */
    private fun seenSize(progress: Float, place: Rect): Size {
        val landed = Size(
            width = minOf(place.width, window.width.toFloat()),
            height = minOf(place.height, window.height.toFloat())
        )

        return lerp(start.size, landed, progress)
    }

    /** Whether both ends of the flight are measured. */
    internal val hasPlaces: Boolean
        get() = !start.isEmpty && !place.isEmpty

    /** How the layer of the list is drawn: scaled around [pivot] and moved by [shift]. */
    internal data class ListPosition(val pivot: Offset, val scale: Float, val shift: Offset)

    /** [visible] is the seen part of the photo, [visibleShift] is how far it is from the middle of the photo. */
    internal data class Position(val scale: Float, val shift: Offset, val visible: Size, val visibleShift: Offset)
}

/** One for the stack of the root screens; `null` where photos open without a flight (a preview, a test of a screen). */
val LocalPhotoFlight = staticCompositionLocalOf<PhotoFlight?> { null }

/**
 * 0 is the photo in the list, 1 is the photo on its screen. The transition of the root gives each screen of a photo its
 * own one and `null` to a screen that opens or leaves without a flight.
 */
val LocalPhotoFlightProgress = compositionLocalOf<State<Float>?> { null }

/** The card a flight starts from: [modifier] goes on it, [begin] is called with its press. */
class PhotoFlightStart internal constructor(
    private val flight: PhotoFlight?,
    private val card: PhotoCardUi,
    private val window: IntSize
) {
    /** Where the card is laid out now. */
    private var coordinates: LayoutCoordinates? = null

    /** Follows the place of the card. */
    val modifier: Modifier = if (flight == null) Modifier else Modifier.onPlaced { coordinates = it }

    /** [pictureShift] is how far the picture is moved inside its card. */
    fun begin(pictureShift: Offset = Offset.Zero) {
        val placed = coordinates?.takeIf { it.isAttached } ?: return
        flight?.begin(
            card = card,
            start = Rect(placed.positionInRoot(), placed.size.toSize()),
            window = window,
            pictureShift = pictureShift
        )
    }
}

/** The start of a flight out of the card of [card], kept while the card and the window stay the same. */
@Composable
fun rememberPhotoFlightStart(card: PhotoCardUi): PhotoFlightStart {
    val flight = LocalPhotoFlight.current
    val window = LocalWindowInfo.current.containerSize

    return remember(flight, card, window) { PhotoFlightStart(flight = flight, card = card, window = window) }
}

/**
 * The photo on its own screen: it comes from its card and returns there. It goes on the whole photo, in its own
 * proportions: a photo already cut for the window would not look like the one on the card.
 */
@Composable
fun Modifier.photoFlight(): Modifier {
    val flight = LocalPhotoFlight.current
    val progress = LocalPhotoFlightProgress.current

    // The chain is the same with and without a flight: the photo is not laid out anew when a flight ends.
    return onPlaced { placed -> flight?.place = Rect(placed.positionInRoot(), placed.size.toSize()) }
        .graphicsLayer {
            val flown = progress?.value ?: 1f
            val isFlying = flight != null && flown < 1f && !flight.place.isEmpty
            if (isFlying) drawOnTheWay(flight, flown)
        }
}

/** Puts the layer of the photo where [flight] has it at [progress] and cuts it to the seen part. */
private fun GraphicsLayerScope.drawOnTheWay(flight: PhotoFlight, progress: Float) {
    val position = flight.at(progress = progress, place = flight.place)

    alpha = (progress / LANDING_SHARE).coerceIn(0f, 1f)
    scaleX = position.scale
    scaleY = position.scale
    translationX = position.shift.x
    translationY = position.shift.y
    clip = true
    shape = VisibleShape(position.visible, position.visibleShift)
}

/** The screen with the list a photo flies out of: 0 is the list at rest, 1 is the photo on its screen. */
fun Modifier.growListAroundCard(flight: PhotoFlight, progress: State<Float>): Modifier = graphicsLayer {
    val flown = progress.value
    val isGrowing = flown > 0f && flight.hasPlaces
    if (isGrowing) growList(flight, flown)
}

/** Scales and moves the layer of the list so that the pressed card stays under the photo. */
private fun GraphicsLayerScope.growList(flight: PhotoFlight, progress: Float) {
    val position = flight.listAt(progress)

    transformOrigin = TransformOrigin(
        pivotFractionX = position.pivot.x / size.width,
        pivotFractionY = position.pivot.y / size.height
    )
    scaleX = position.scale
    scaleY = position.scale
    translationX = position.shift.x
    translationY = position.shift.y
}

/** What lies around the photo: it comes in from below when the photo is almost in its place. */
@Composable
fun Modifier.showAfterPhotoFlight(): Modifier {
    val appPadding = AppTheme.padding

    val progress = LocalPhotoFlightProgress.current

    return graphicsLayer {
        val shown = (((progress?.value ?: 1f) - AROUND_START) / (1f - AROUND_START)).coerceIn(0f, 1f)
        alpha = shown
        translationY = appPadding.large.toPx() * (1f - shown)
    }
}

/** The part of [size] that is [shift] away from the middle of the element. */
private class VisibleShape(private val size: Size, private val shift: Offset) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rectangle(
            Rect(
                offset = Offset((size.width - this.size.width) / 2, (size.height - this.size.height) / 2) + shift,
                size = this.size
            )
        )
}