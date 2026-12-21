package com.syeyoung.assistant.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.unit.Velocity

/**
 * Pinch to zoom, and (while zoomed) one finger to pan, seen before anything inside gets them: a pinch
 * never also scrolls a list inside, and while not zoomed one finger is left to it (to scroll as usual).
 * [onZoom] gets the point between the fingers (to zoom about it) and the change in scale; [onPan] a
 * move in screen pixels; [onFling] the velocity when a one-finger pan ends.
 */
fun Modifier.zoomGestures(
    isZoomed: () -> Boolean,
    onZoom: (centroid: Offset, change: Float) -> Unit,
    onPan: (Offset) -> Unit,
    onFling: (Velocity) -> Unit = {},
): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val tracker = VelocityTracker()
        var panned = false
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val pressed = event.changes.filter { it.pressed }
            if (pressed.size >= 2) {
                val change = event.calculateZoom()
                if (change != 1f) onZoom(event.calculateCentroid(), change)
                val pan = event.calculatePan()
                if (isZoomed() && pan != Offset.Zero) onPan(pan)
                event.changes.forEach { it.consume() }
                // A pinch doesn't end in a fling.
                panned = false
                tracker.resetTracking()
            } else if (pressed.size == 1 && isZoomed()) {
                val c = pressed[0]
                tracker.addPosition(c.uptimeMillis, c.position)
                val d = c.positionChange()
                if (d != Offset.Zero) { onPan(d); panned = true }
                c.consume()
            }
        } while (event.changes.any { it.pressed })
        if (panned && isZoomed()) onFling(tracker.calculateVelocity())
    }
}
