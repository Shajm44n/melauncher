package io.shah.spaceslauncher.ui.theme.art

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

data class ArtPalette(val sky: List<Color>, val sun: Color, val lines: List<Color>, val ground: List<Color>)

/** Generated landscape art: the sky follows the time of day; the shapes follow the seed. */
object ArtGenerator {
    private val dawn = ArtPalette(
        sky = listOf(Color(0xFF2B2D55), Color(0xFF8A5A7A), Color(0xFFF2A07B)), sun = Color(0xFFFFD6A0),
        lines = listOf(Color(0x66FFE2C8), Color(0x44FFC6A8)), ground = listOf(Color(0xFF5A3F5E), Color(0xFF2C2340)),
    )
    private val day = ArtPalette(
        sky = listOf(Color(0xFF3F7FB8), Color(0xFF8DBBD9), Color(0xFFE8D9B8)), sun = Color(0xFFFFF1C4),
        lines = listOf(Color(0x66FFFFFF), Color(0x44E6F2FA)), ground = listOf(Color(0xFF4E7A6A), Color(0xFF2E4D47)),
    )
    private val dusk = ArtPalette(
        sky = listOf(Color(0xFF13213A), Color(0xFF3B2D4F), Color(0xFFC46B4E)), sun = Color(0xFFFFB37A),
        lines = listOf(Color(0x66FFC9A3), Color(0x44E79A7A)), ground = listOf(Color(0xFF3A2540), Color(0xFF160F22)),
    )
    private val night = ArtPalette(
        sky = listOf(Color(0xFF05070F), Color(0xFF101A33), Color(0xFF26304F)), sun = Color(0xFFE6E8F0),
        lines = listOf(Color(0x33C8D2F0), Color(0x22A8B4D8)), ground = listOf(Color(0xFF141A2C), Color(0xFF070910)),
    )

    fun palette(hourOfDay: Int): ArtPalette = when (Math.floorMod(hourOfDay, 24)) {
        in 5 until 10 -> dawn
        in 10 until 17 -> day
        in 17 until 21 -> dusk
        else -> night
    }

    fun draw(scope: DrawScope, palette: ArtPalette, seed: Long) = with(scope) {
        val r = Random(seed)
        val w = size.width; val h = size.height
        drawRect(Brush.verticalGradient(palette.sky, 0f, h * 0.72f))
        if (palette == night) repeat(60) {
            drawCircle(Color.White.copy(alpha = 0.25f + r.nextFloat() * 0.5f), 0.6f + r.nextFloat() * 1.4f, Offset(r.nextFloat() * w, r.nextFloat() * h * 0.6f))
        }
        val sun = Offset(w * (0.25f + r.nextFloat() * 0.5f), h * (0.42f + r.nextFloat() * 0.12f))
        val sunR = w * (0.12f + r.nextFloat() * 0.06f)
        drawCircle(Brush.radialGradient(listOf(palette.sun.copy(alpha = 0.45f), Color.Transparent), sun, sunR * 3), sunR * 3, sun)
        drawCircle(palette.sun, sunR, sun)
        val stroke = Stroke(width = w * 0.004f + 1f)
        repeat(7) { i ->
            val y0 = h * (0.30f + i * 0.045f + r.nextFloat() * 0.02f)
            val amp = h * (0.004f + r.nextFloat() * 0.01f)
            val freq = 1.5f + r.nextFloat() * 2.5f
            val phase = r.nextFloat() * 2f * PI.toFloat()
            val path = Path().apply {
                moveTo(0f, y0)
                var x = 0f
                while (x <= w) { lineTo(x, y0 + amp * sin(freq * 2f * PI.toFloat() * x / w + phase)); x += w / 60f }
            }
            drawPath(path, palette.lines[i % palette.lines.size], style = stroke)
        }
        repeat(3) { layer ->
            val base = h * (0.64f + layer * 0.07f)
            val amp = h * (0.02f + r.nextFloat() * 0.03f)
            val freq = 0.8f + r.nextFloat() * 1.5f
            val phase = r.nextFloat() * 2f * PI.toFloat()
            val path = Path().apply {
                moveTo(0f, h)
                var x = 0f
                while (x <= w) { lineTo(x, base + amp * sin(freq * 2f * PI.toFloat() * x / w + phase)); x += w / 60f }
                lineTo(w, h); close()
            }
            val c = palette.ground
            drawPath(path, Brush.verticalGradient(listOf(c[0].copy(alpha = 0.6f + layer * 0.2f), c[1]), base - amp, h))
        }
    }
}
