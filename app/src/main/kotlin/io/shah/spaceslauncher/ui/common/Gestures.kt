package io.shah.spaceslauncher.ui.common

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/** A deliberate swipe up (≥ 80 dp) calls [onSwipeUp]. */
@Composable
fun Modifier.swipeUp(onSwipeUp: () -> Unit): Modifier {
    val threshold = with(LocalDensity.current) { 80.dp.toPx() }
    val callback = rememberUpdatedState(onSwipeUp)
    return pointerInput(Unit) {
        var total = 0f
        detectVerticalDragGestures(
            onDragStart = { total = 0f },
            onDragEnd = { if (total < -threshold) callback.value() },
        ) { _, dy -> total += dy }
    }
}
