package io.shah.spaceslauncher.ui.common

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * Exactly [fingers] (2 or 3) fingers moving sideways together (mean travel ≥ 80 dp, more than twice the vertical
 * travel) change Space: left = next, right = previous. One switch per gesture.
 */
@Composable
fun Modifier.fingerSwipe(fingers: Int, enabled: Boolean, onLeft: () -> Unit, onRight: () -> Unit): Modifier {
    if (!enabled) return this
    val threshold = with(LocalDensity.current) { 80.dp.toPx() }
    val haptics = LocalHapticFeedback.current
    val left = rememberUpdatedState(onLeft)
    val right = rememberUpdatedState(onRight)
    return pointerInput(Unit) {
        awaitEachGesture {
            val starts = mutableMapOf<PointerId, Offset>()
            var fired = false
            var tooMany = false
            do {
                // Initial pass: watch before children (vertical swipe, lists) act on the same events.
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val down = event.changes.filter { it.pressed }
                down.forEach { starts.putIfAbsent(it.id, it.position) }
                if (down.size > fingers) tooMany = true
                if (!fired && !tooMany && down.size == fingers && down.all { it.id in starts }) {
                    val dx = down.map { it.position.x - starts.getValue(it.id).x }.average().toFloat()
                    val dy = down.map { it.position.y - starts.getValue(it.id).y }.average().toFloat()
                    if (abs(dx) >= threshold && abs(dx) > 2 * abs(dy)) {
                        fired = true
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (dx < 0) left.value() else right.value()
                    }
                }
                if (fired) event.changes.forEach { it.consume() }
            } while (event.changes.any { it.pressed })
        }
    }
}
