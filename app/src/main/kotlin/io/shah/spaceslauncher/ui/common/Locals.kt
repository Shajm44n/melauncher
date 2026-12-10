package io.shah.spaceslauncher.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import io.shah.spaceslauncher.apps.IconLoader
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val LocalIconLoader = compositionLocalOf<IconLoader?> { null }
/** The current Space's third-party icon pack, if it uses one. */
val LocalIconPack = compositionLocalOf<String?> { null }

/** A fixed "now" for screenshots; null means the live clock. */
val LocalNow = compositionLocalOf<Long?> { null }

/** The current time, updated at each minute boundary. */
@Composable
fun rememberNow(): Long {
    LocalNow.current?.let { return it }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000 - now % 60_000)
            now = System.currentTimeMillis()
        }
    }
    return now
}

/** Milliseconds left in a Focus session, counting down each second on screen (fixed in tests). */
@Composable
fun rememberFocusLeft(endsAtMs: Long, leftMs: Long): Long {
    if (LocalNow.current != null) return leftMs
    var left by remember(endsAtMs) { mutableLongStateOf(leftMs) }
    LaunchedEffect(endsAtMs) {
        while (left > 0) {
            left = (endsAtMs - System.currentTimeMillis()).coerceAtLeast(0)
            delay(1_000 - (left % 1_000).coerceAtMost(999))
        }
    }
    return left
}

/** 1 452 000 → "24:12". */
fun countdownText(ms: Long): String {
    val s = (ms + 999) / 1_000
    return "%d:%02d".format(s / 60, s % 60)
}

/** How much of today has passed, 0–100. */
fun dayPercent(now: Long): Int {
    val t = java.time.Instant.ofEpochMilli(now).atZone(java.time.ZoneId.systemDefault()).toLocalTime()
    return t.toSecondOfDay() * 100 / 86_400
}

fun timeText(now: Long): String = SimpleDateFormat("H:mm", Locale.getDefault()).format(Date(now))
fun dateText(now: Long, pattern: String): String = SimpleDateFormat(pattern, Locale.getDefault()).format(Date(now))
fun hourOf(now: Long): Int = SimpleDateFormat("H", Locale.US).format(Date(now)).toInt()

/** 80 → "1 h 20 min", 45 → "45 min", 120 → "2 h". */
fun durationText(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h == 0 -> "$m min"
        m == 0 -> "$h h"
        else -> "$h h $m min"
    }
}
