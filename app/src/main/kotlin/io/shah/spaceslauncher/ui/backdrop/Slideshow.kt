package io.shah.spaceslauncher.ui.backdrop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import io.shah.spaceslauncher.ui.common.LocalPhotoLoader

object Slideshow {
    /** Seconds each photo stays, the last [FADE] of them fading into the next. */
    const val HOLD = 9f
    const val FADE = 1.6f
    /** Seconds for a lone photo to zoom in and back out again. */
    const val BREATH = 40f
}

/** Which photo shows at [t] seconds: [progress] 0..1 through its time, [mix] how far the next has faded in. */
data class SlideFrame(val current: Int, val next: Int, val progress: Float, val mix: Float)

fun slideAt(t: Float, count: Int): SlideFrame {
    // A lone photo zooms in and back out smoothly, so it never snaps back to the start.
    if (count <= 1) return SlideFrame(0, 0, 0.5f - 0.5f * kotlin.math.cos(t * 2f * kotlin.math.PI.toFloat() / Slideshow.BREATH), 0f)
    val slot = (t / Slideshow.HOLD).toInt()
    val within = t - slot * Slideshow.HOLD
    val current = slot % count
    val mix = ((within - (Slideshow.HOLD - Slideshow.FADE)) / Slideshow.FADE).coerceIn(0f, 1f)
    return SlideFrame(current, (current + 1) % count, within / Slideshow.HOLD, mix)
}

/**
 * The Space's photos as a slow slideshow: each one drifts and zooms a little (Ken Burns) and fades into the next,
 * under a warm veil so white text stays readable. Only the showing photo and the next are kept in memory.
 * Returns a draw call (glass panels blur it), or null when there are no photos.
 */
@Composable
fun rememberPhotoBackdrop(photos: List<String>, live: Boolean, cool: Boolean = false): (DrawScope.() -> Unit)? {
    if (photos.isEmpty()) return null
    val loader = LocalPhotoLoader.current
    val on = liveAllowed(live)
    val time = rememberSceneTime(on)
    val tilt = rememberTilt(on)
    val loaded = remember(photos) { mutableStateMapOf<String, ImageBitmap>() }
    val showing by remember(photos) { derivedStateOf { slideAt(time.value, photos.size).current } }
    LaunchedEffect(photos, showing, loader) {
        val want = listOf(photos[showing], photos[(showing + 1) % photos.size])
        loaded.keys.filter { it !in want }.forEach { loaded.remove(it) }
        for (name in want) if (name !in loaded) loader?.load(name, thumb = false)?.let { loaded[name] = it }
    }
    return remember(photos) {
        {
            val f = slideAt(time.value, photos.size)
            drawRect(Brush.verticalGradient(if (cool) listOf(Color(0xFF1E2630), Color(0xFF0E1318)) else listOf(Color(0xFF3A1F2E), Color(0xFF1E1016))))
            loaded[photos[f.current]]?.let { kenBurns(it, f.current, f.progress, tilt.value, 1f) }
            if (f.mix > 0f) loaded[photos[f.next]]?.let { kenBurns(it, f.next, 0f, tilt.value, f.mix) }
            if (cool) coolVeil() else warmVeil()
        }
    }
}

/** Draws [image] covering the screen, zoomed in a little more as [progress] goes on, each photo drifting its own way. */
private fun DrawScope.kenBurns(image: ImageBitmap, index: Int, progress: Float, tilt: Offset, alpha: Float) {
    if (size.width == 0f) return
    val zoom = 1.08f + 0.08f * progress
    val cover = maxOf(size.width / image.width, size.height / image.height) * zoom
    val w = size.width / cover; val h = size.height / cover
    val dirs = listOf(Offset(1f, 0.4f), Offset(-1f, 0.2f), Offset(0.3f, -1f), Offset(-0.5f, 1f))
    val d = dirs[index % dirs.size]
    val spareX = (image.width - w) / 2; val spareY = (image.height - h) / 2
    val cx = image.width / 2f + spareX * (d.x * (progress - 0.5f) * 0.9f - tilt.x * 0.25f)
    val cy = image.height / 2f + spareY * (d.y * (progress - 0.5f) * 0.9f - tilt.y * 0.25f)
    val left = (cx - w / 2).coerceIn(0f, image.width - w); val top = (cy - h / 2).coerceIn(0f, image.height - h)
    drawImage(
        image, srcOffset = IntOffset(left.toInt(), top.toInt()), srcSize = IntSize(w.toInt().coerceAtLeast(1), h.toInt().coerceAtLeast(1)),
        dstSize = IntSize(size.width.toInt(), size.height.toInt()), alpha = alpha,
    )
}

/** Work's veil: neutral, no warm tint; darker at the top and bottom where the words sit. */
private fun DrawScope.coolVeil() {
    drawRect(Brush.verticalGradient(0f to Color(0x99091018), 0.3f to Color(0x26091018), 0.55f to Color(0x0D091018), 0.78f to Color(0x66091018), 1f to Color(0xCC091018)))
}

/** A warm, golden-hour veil: darker at the top and bottom where the words sit. */
private fun DrawScope.warmVeil() {
    drawRect(Color(0xFFFF9A4A).copy(alpha = 0.10f))
    drawRect(Brush.verticalGradient(0f to Color(0x8C1A0C10), 0.28f to Color(0x1A1A0C10), 0.55f to Color(0x00000000), 0.78f to Color(0x661A0C10), 1f to Color(0xD91A0C10)))
}
