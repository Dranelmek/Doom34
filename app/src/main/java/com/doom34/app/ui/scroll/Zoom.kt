package com.doom34.app.ui.scroll

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.unit.IntSize

/**
 * Zoom math, kept pure so it can be unit-tested. Content is drawn scaled by [scale] around its center, then shifted by [offset].
 * A content point p is drawn at: center + (p − center) · scale + offset.
 */
object ZoomMath {
    const val MIN_SCALE = 1f
    const val MAX_SCALE = 5f
    const val DOUBLE_TAP_SCALE = 2.5f

    data class Transform(val scale: Float, val offset: Offset)

    /**
     * Applies one gesture step: zoom by [zoom] around [centroid] (layout coordinates of a [size] box), then [pan].
     * The content point under the fingers stays under the fingers, and the offset is clamped so no empty gap shows at the edges.
     */
    fun apply(current: Transform, centroid: Offset, pan: Offset, zoom: Float, size: IntSize): Transform {
        val newScale = (current.scale * zoom).coerceIn(MIN_SCALE, MAX_SCALE)
        val ratio = newScale / current.scale
        val center = Offset(size.width / 2f, size.height / 2f)
        val raw = (centroid - center) * (1 - ratio) + current.offset * ratio + pan
        return Transform(newScale, clamp(raw, newScale, size))
    }

    /** Max pan in each direction is half the extra size the zoom adds. */
    fun clamp(offset: Offset, scale: Float, size: IntSize): Offset {
        val maxX = size.width * (scale - 1) / 2f
        val maxY = size.height * (scale - 1) / 2f
        return Offset(offset.x.coerceIn(-maxX, maxX), offset.y.coerceIn(-maxY, maxY))
    }
}

/** Zoom and pan state for one piece of media. */
@Stable
class ZoomState {
    var scale by mutableFloatStateOf(1f)
        private set
    var offset by mutableStateOf(Offset.Zero)
        private set

    val isZoomed: Boolean get() = scale > 1.01f

    fun reset() {
        animation?.cancel()
        scale = 1f
        offset = Offset.Zero
    }

    internal fun apply(centroid: Offset, pan: Offset, zoom: Float, size: IntSize) {
        val t = ZoomMath.apply(ZoomMath.Transform(scale, offset), centroid, pan, zoom, size)
        scale = t.scale
        offset = t.offset
    }

    private var animation: Job? = null

    /** Stops a running double-tap animation (a new pinch takes over from wherever it is). */
    fun stopAnimation() {
        animation?.cancel()
    }

    /**
     * Double-tap: smoothly zoom in to [ZoomMath.DOUBLE_TAP_SCALE] at [tap], or, if already zoomed, all the way back out.
     * Both scale and offset are interpolated in a straight line, which stays within the pan limits the whole way, because
     * the limit grows and shrinks linearly with the scale too.
     */
    fun toggleAt(tap: Offset, size: IntSize, scope: CoroutineScope) {
        val target = if (isZoomed) {
            ZoomMath.Transform(1f, Offset.Zero)
        } else {
            ZoomMath.apply(ZoomMath.Transform(scale, offset), tap, Offset.Zero, ZoomMath.DOUBLE_TAP_SCALE / scale, size)
        }
        val startScale = scale
        val startOffset = offset
        animation?.cancel()
        animation = scope.launch {
            animate(0f, 1f, animationSpec = tween(DOUBLE_TAP_ANIMATION_MS, easing = FastOutSlowInEasing)) { f, _ ->
                scale = lerp(startScale, target.scale, f)
                offset = lerp(startOffset, target.offset, f)
            }
        }
    }

    private companion object {
        const val DOUBLE_TAP_ANIMATION_MS = 250
    }
}

@Composable
fun rememberZoomState(): ZoomState = remember { ZoomState() }

/**
 * Pinch-to-zoom that leaves scrolling and taps alone:
 * - Two or more fingers: zoom and pan right away.
 * - One finger while zoomed in: pan, but only once it has moved past the touch slop. Until then nothing is consumed, so
 *   a (double) tap still reaches the caller's tap detector. Consuming those tiny movements would cancel the tap, which
 *   is why double-tap used to be unable to zoom back out.
 * - One finger at normal size: never consumed, so the parent scroll or pager gets it, and swiping between posts works.
 * Double-tap is handled by the caller (see [ZoomState.toggleAt]).
 */
fun Modifier.pinchToZoom(state: ZoomState): Modifier = this
    .pointerInput(state) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            var transforming = false
            var travel = Offset.Zero
            do {
                val event = awaitPointerEvent()
                val fingers = event.changes.count { it.pressed }
                if (fingers >= 2 || state.isZoomed) {
                    val pan = event.calculatePan()
                    if (!transforming) {
                        travel += pan
                        transforming = fingers >= 2 || travel.getDistance() > viewConfiguration.touchSlop
                        if (transforming) state.stopAnimation()
                    }
                    if (transforming) {
                        val centroid = event.calculateCentroid(useCurrent = true)
                        if (centroid != Offset.Unspecified) {
                            state.apply(centroid, pan, event.calculateZoom(), size)
                        }
                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                    }
                }
            } while (event.changes.any { it.pressed })
            // Pinched back to (almost) normal size: snap back exactly. Only after a real pinch or pan, never after a tap,
            // or this would cut off a double-tap zoom animation that has just started.
            if (transforming && state.scale < 1.05f) state.reset()
        }
    }
    .graphicsLayer {
        scaleX = state.scale
        scaleY = state.scale
        translationX = state.offset.x
        translationY = state.offset.y
    }
