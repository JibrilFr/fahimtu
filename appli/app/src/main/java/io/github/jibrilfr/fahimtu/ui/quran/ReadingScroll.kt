package io.github.jibrilfr.fahimtu.ui.quran

import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import io.github.jibrilfr.fahimtu.data.QuranWord
import kotlin.math.abs
import kotlin.math.sign

/** Positions on screen (window pixels) of the verses and of the tracked words: to keep them visible. */
internal class ReadingBounds {
    var screen: Rect? = null
    val verses = HashMap<Int, Rect>()
    val words = HashMap<Pair<Int, Int>, Rect>()

    /**
     * All the words shown, with their place (tracked live by Compose, with no computation during scrolling):
     * to find the word tapped through the scrim of the sheet.
     */
    val wordPlaces = HashMap<Pair<Int, Int>, Pair<LayoutCoordinates, QuranWord>>()

    /** The word shown at point [p] (window pixels), if there is one. */
    fun wordAt(p: Offset): QuranWord? = wordPlaces.values.firstOrNull { (place, _) ->
        place.isAttached && place.boundsInWindow().contains(p)
    }?.second
}

/** The verse at the top of the reading zone (just under the compact header); 0 = header of the surah. */
internal fun LazyListState.topVerse(zoneTop: Float): Int {
    val info = layoutInfo
    return info.visibleItemsInfo.firstOrNull { it.offset - info.viewportStartOffset + it.size > zoneTop + 2f }?.index
        ?: firstVisibleItemIndex
}

/**
 * The verse being read: the highest one that fits entirely between [top] and [bottom] (pixels from the top of
 * the list); 0 = the header of the surah. A verse taller than the screen never fits entirely: it is then
 * the one at the top of the reading zone.
 */
internal fun LazyListState.readVerse(top: Float, bottom: Float, zoneTop: Float, verseCount: Int): Int {
    val info = layoutInfo
    val whole = info.visibleItemsInfo.firstOrNull {
        val itemTop = it.offset - info.viewportStartOffset
        it.index <= verseCount && itemTop >= top - 2f && itemTop + it.size <= bottom + 2f
    }
    return (whole?.index ?: topVerse(zoneTop)).coerceAtMost(verseCount)
}

internal suspend fun awaitLayout() = repeat(2) { withFrameNanos { } }

/**
 * Scrolls so that [target] fits between [top] and [bottom] (window pixels).
 * [toTop]: if it goes out, it is brought up to the very top of the zone (recited verse); otherwise the scroll is minimal.
 */
internal suspend fun LazyListState.keepVisible(target: Rect, top: Float, bottom: Float, toTop: Boolean) {
    val delta = shiftToShow(target.top, target.bottom, top, bottom, toTop)
    if (abs(delta) > 1f) animateScrollBy(delta)
}

/** How much to scroll so that what goes from [start] to [end] fits between [top] and [bottom]; 0 if it already does. */
internal fun shiftToShow(start: Float, end: Float, top: Float, bottom: Float, toTop: Boolean): Float = when {
    start < top -> start - top
    end > bottom -> if (toTop) start - top else minOf(end - bottom, start - top)
    else -> 0f
}

/**
 * The part of a movement of the finger ([delta], down if positive) that a verse from [start] to [end] may follow: until its
 * end reaches [bottom], or its start reaches [top]. A verse that already fits does not move.
 */
internal fun allowedDrag(delta: Float, start: Float, end: Float, top: Float, bottom: Float): Float =
    if (delta < 0f) maxOf(delta, minOf(0f, bottom - end)) else minOf(delta, maxOf(0f, top - start))

/** Beyond this number of verses, we first jump closer: scrolling all the way would take too long. */
private const val MAX_GLIDE = 6
private const val GLIDE_FROM = 3

/** Scrolls smoothly to the item [index], placed at [offset] pixels. */
internal suspend fun LazyListState.glideTo(index: Int, offset: Int) {
    val distance = index - firstVisibleItemIndex
    if (abs(distance) > MAX_GLIDE) scrollToItem((index - distance.sign * GLIDE_FROM).coerceAtLeast(0))
    animateScrollToItem(index, offset)
}
