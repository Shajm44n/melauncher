package io.shah.spaceslauncher.ui.access

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.shah.spaceslauncher.apps.InstalledApp
import io.shah.spaceslauncher.ui.HomeActions
import io.shah.spaceslauncher.ui.theme.ThemeTokens
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** How many apps the spiral shows at once (about three turns). */
internal const val SPIRAL_VISIBLE = 24
private const val INNER_DP = 60f      // radius where the spiral starts, around the centre app
private const val TURN_GAP_DP = 62f   // between one turn and the next
private const val STEP_DP = 60f       // between neighbours along the spiral
private const val DRAG_DP_PER_APP = 40f

/**
 * Where app number [p] (0 = the centre; fractional while winding) sits, in dp from the centre. From 1 on, apps sit
 * evenly along an Archimedean spiral r = r0 + bθ (arc length s ≈ r0·θ + bθ²/2), turned by [turn] radians.
 */
internal fun spiralPoint(p: Float, turn: Float): Offset {
    if (p <= 0f) return Offset.Zero
    if (p < 1f) return spiralPoint(1f, turn) * p
    val b = TURN_GAP_DP / (2 * PI).toFloat()
    val s = (p - 1f) * STEP_DP
    val theta = (-INNER_DP + sqrt(INNER_DP * INNER_DP + 2f * b * s)) / b
    val r = INNER_DP + b * theta
    return Offset(r * cos(theta + turn), r * sin(theta + turn))
}

/** Apps along a spiral, home apps at the centre. Drag up or around to wind it inwards; down or back to unwind. */
@Composable
internal fun SpiralAccess(apps: List<InstalledApp>, actions: HomeActions, tokens: ThemeTokens) {
    val wind = remember(apps) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val px = LocalDensity.current.density
    val max = (apps.size - 1).coerceAtLeast(0).toFloat()
    BoxWithConstraints(
        Modifier.fillMaxSize().testTag("spiral").pointerInput(apps) {
            val centre = Offset(size.width / 2f, size.height / 2f)
            detectDragGestures(
                onDragEnd = { scope.launch { wind.animateTo(wind.value.roundToInt().toFloat()) } },
            ) { change, drag ->
                val before = change.position - drag - centre
                val after = change.position - centre
                // Round and round: a full turn moves about six apps; plain up/down drags work too.
                var dAngle = atan2(after.y, after.x) - atan2(before.y, before.x)
                if (dAngle > PI) dAngle -= (2 * PI).toFloat() else if (dAngle < -PI) dAngle += (2 * PI).toFloat()
                val byTurn = if (after.getDistance() > 60 * px) dAngle / (2 * PI).toFloat() * 6f else 0f
                val byDrag = -drag.y / (DRAG_DP_PER_APP * px)
                val next = (wind.value + byTurn + byDrag).coerceIn(0f, max)
                scope.launch { wind.snapTo(next) }
            }
        },
    ) {
        val w = wind.value
        val first = w.toInt()
        val turn = -w * 0.9f
        // A faint line along the spiral, so its shape reads even with few apps.
        val line = tokens.panelBorder.copy(alpha = 0.55f)
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2, size.height / 2)
            var prev = c + spiralPoint(1f, turn) * density
            var q = 1.1f
            val end = minOf(SPIRAL_VISIBLE + 0.5f, apps.size - 1 - w)
            while (q <= end) {
                val next = c + spiralPoint(q, turn) * density
                drawLine(line, prev, next, strokeWidth = 1.5f * density)
                prev = next; q += 0.1f
            }
        }
        apps.subList(first.coerceAtMost(apps.size), (first + SPIRAL_VISIBLE + 1).coerceAtMost(apps.size)).forEachIndexed { k, app ->
            val p = first + k - w
            val at = spiralPoint(p, turn)
            val size = if (p < 0.5f) 72.dp else (56f - p * 0.4f).coerceAtLeast(44f).dp
            Box(
                Modifier.align(Alignment.Center)
                    .offset { IntOffset((at.x * px).roundToInt(), (at.y * px).roundToInt()) }
                    .size(size.coerceAtLeast(48.dp)).clip(CircleShape)
                    .background(tokens.panel)
                    .alpha(if (p < 0f) (1f + p * 2f).coerceIn(0f, 1f) else 1f)
                    .clickable { actions.onAppTap(app) }.named(app.label),
                contentAlignment = Alignment.Center,
            ) { AppGlyph(app, tokens, size * 0.8f) }
        }
        // The name of the app at the centre.
        apps.getOrNull(w.roundToInt())?.let { app ->
            Text(app.label, color = tokens.ink, fontFamily = tokens.displayFont, fontSize = 18.sp, textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 24.dp))
        }
    }
}
