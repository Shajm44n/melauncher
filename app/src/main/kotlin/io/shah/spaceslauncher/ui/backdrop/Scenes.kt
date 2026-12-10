package io.shah.spaceslauncher.ui.backdrop

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import io.shah.spaceslauncher.model.Space
import io.shah.spaceslauncher.model.ThemeId
import io.shah.spaceslauncher.model.showsDrawnSky
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** A living background: drawn fresh each frame from the time, the phone's tilt and the hour of day. */
enum class Scene { HOLO, LIQUID, SKY, COSMOS, MOONLIT, EMBERS, HEARTH }

fun sceneFor(theme: ThemeId): Scene = when (theme) {
    ThemeId.MONO -> Scene.HOLO
    ThemeId.GLASS -> Scene.LIQUID
    ThemeId.ART -> Scene.SKY
    ThemeId.BLACK -> Scene.COSMOS
    ThemeId.NIGHT -> Scene.MOONLIT
    ThemeId.FROST -> Scene.EMBERS
    ThemeId.HEARTH -> Scene.HEARTH
}

/** A Space's scene: Work (the Monochrome look) can borrow Home's sky, which follows the hour. */
fun sceneFor(space: Space): Scene = if (space.showsDrawnSky) Scene.HEARTH else sceneFor(space.theme)

/**
 * [t]: seconds, [tilt]: -1..1 on each axis (left/right, forward/back), [hour]: 0..24 local time.
 * Everything is a pure function of these, so the same moment always looks the same (tests, the lock-screen still).
 */
fun DrawScope.drawScene(scene: Scene, t: Float, tilt: Offset, hour: Float) {
    val time = t % 7200f
    when (scene) {
        Scene.HOLO -> holo(time, tilt)
        Scene.LIQUID -> liquid(time, tilt)
        Scene.SKY -> sky(time, tilt, hour)
        Scene.COSMOS -> cosmos(time, tilt)
        Scene.MOONLIT -> moonlit(time, tilt)
        Scene.EMBERS -> embers(time, tilt)
        Scene.HEARTH -> hearth(time, tilt, hour)
    }
}

// ---- shared pieces ----

/** One design unit: scenes are laid out for a 412-wide screen and scale with it. */
private val DrawScope.u get() = size.width / 412f

private fun DrawScope.shift(tilt: Offset, depth: Float) = Offset(tilt.x * depth * 30f * u, tilt.y * depth * 22f * u)

private fun DrawScope.glow(c: Color, center: Offset, r: Float, alpha: Float = 1f) {
    if (r <= 0f) return
    drawCircle(Brush.radialGradient(0f to c.copy(alpha = alpha), 0.55f to c.copy(alpha = alpha * 0.45f), 1f to c.copy(alpha = 0f), center = center, radius = r), r, center)
}

/** A colour cloud that wanders on a slow figure-eight. */
private class Drift(val color: Color, val alpha: Float, val cx: Float, val cy: Float, val ax: Float, val ay: Float, val speed: Float, val phase: Float, val r: Float, val depth: Float)

private fun DrawScope.drift(d: Drift, t: Float, tilt: Offset) {
    val c = Offset(
        size.width * (d.cx + d.ax * sin(t * d.speed + d.phase)),
        size.height * (d.cy + d.ay * cos(t * d.speed * 0.8f + d.phase * 1.3f)),
    ) + shift(tilt, d.depth)
    glow(d.color, c, size.width * d.r, d.alpha)
}

/** Rolling ground from a few sines, filled to the bottom. */
private fun DrawScope.ridge(baseY: Float, amp: Float, seed: Int, color: Color, offset: Offset) {
    val r = Random(seed)
    val f1 = 1.2f + r.nextFloat(); val f2 = 2.6f + r.nextFloat() * 2f; val p1 = r.nextFloat() * 6f; val p2 = r.nextFloat() * 6f
    val path = Path().apply {
        moveTo(-60f * u + offset.x, size.height)
        var x = -60f * u
        while (x <= size.width + 60f * u) {
            val k = x / size.width * 2f * PI.toFloat()
            lineTo(x + offset.x, baseY + offset.y + amp * (0.65f * sin(k * f1 + p1) + 0.35f * sin(k * f2 + p2)))
            x += 6f * u
        }
        lineTo(size.width + 60f * u + offset.x, size.height); close()
    }
    drawPath(path, color)
}

/** A point of light: position 0..1, radius, twinkle phase and speed. */
private class Star(val x: Float, val y: Float, val r: Float, val phase: Float, val speed: Float)

private fun stars(seed: Int, n: Int) = Random(seed).let { r -> List(n) { Star(r.nextFloat(), r.nextFloat(), 0.4f + r.nextFloat() * 1.3f, r.nextFloat() * 6f, 0.6f + r.nextFloat() * 2f) } }
private val skyStars = stars(3, 140)
private val spaceStars = stars(5, 320)
private val warmStars = stars(9, 70)

private fun twinkle(s: Star, t: Float, rate: Float = 1f) = 0.5f + 0.5f * sin(t * s.speed * rate + s.phase)

// ---- Work: light holographic ----

private val holoDrifts = listOf(
    Drift(Color(0xFF6FE0BE), 0.85f, 0.12f, 0.18f, 0.20f, 0.10f, 0.11f, 0.0f, 0.75f, 0.5f),
    Drift(Color(0xFFAE94FF), 0.85f, 0.88f, 0.30f, 0.18f, 0.14f, 0.09f, 2.0f, 0.80f, 0.8f),
    Drift(Color(0xFFFFA77F), 0.80f, 0.25f, 0.78f, 0.22f, 0.10f, 0.13f, 4.0f, 0.75f, 0.6f),
    Drift(Color(0xFF7DBEFF), 0.80f, 0.85f, 0.88f, 0.15f, 0.12f, 0.10f, 1.0f, 0.70f, 1.0f),
    Drift(Color(0xFFFF9EC4), 0.55f, 0.55f, 0.52f, 0.25f, 0.10f, 0.07f, 5.0f, 0.55f, 0.7f),
)

private fun DrawScope.holo(t: Float, tilt: Offset) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFFF6F4F0), Color(0xFFE9E6E0))))
    holoDrifts.forEach { drift(it, t, tilt) }
    // Silk: a field of fine iridescent lines flowing across the middle, like light on a foil sheet.
    val off = shift(tilt, 1.2f)
    val silk = Brush.linearGradient(
        listOf(Color(0xCC8E7BFF), Color(0xCC4FCFA8), Color(0xCCFFC86B), Color(0xCCFF7FA8), Color(0xCC5FA8FF)),
        Offset(size.width * (0.4f * sin(t * 0.07f)) - 100f * u, 0f), Offset(size.width * (1.1f + 0.4f * sin(t * 0.07f)), size.height * 0.15f),
    )
    for (i in 0 until 30) {
        val f = i / 29f
        val line = Path()
        var x = -20f * u
        while (x <= size.width + 20f * u) {
            val k = x / size.width * 2f * PI.toFloat()
            val y = size.height * (0.40f + 0.16f * f) + off.y +
                sin(k * 1.1f + t * 0.35f + f * 1.6f) * size.height * (0.06f + 0.03f * f) +
                sin(k * 2.3f - t * 0.22f + f * 0.8f) * size.height * 0.015f
            if (x == -20f * u) line.moveTo(x + off.x, y) else line.lineTo(x + off.x, y)
            x += 8f * u
        }
        drawPath(line, silk, alpha = 0.25f + 0.55f * sin(f * PI.toFloat()), style = Stroke((0.8f + 0.9f * sin(f * PI.toFloat())) * u))
    }
    // Fine dot texture, like good paper; drifts the other way when you tilt.
    val step = 18f * u
    val d = shift(tilt, -0.4f)
    val dot = Color(0x12000000)
    var yy = (d.y % step) - step
    while (yy < size.height + step) {
        var xx = (d.x % step) - step
        while (xx < size.width + step) { drawCircle(dot, 0.9f * u, Offset(xx, yy)); xx += step }
        yy += step
    }
}

// ---- Family: liquid glass ----

private val liquidDrifts = listOf(
    Drift(Color(0xFFFF6F61), 0.85f, 0.20f, 0.18f, 0.22f, 0.12f, 0.12f, 0.0f, 0.75f, 0.5f),
    Drift(Color(0xFFC84FE0), 0.75f, 0.85f, 0.35f, 0.18f, 0.15f, 0.10f, 2.2f, 0.70f, 0.7f),
    Drift(Color(0xFF5B6CFF), 0.80f, 0.60f, 0.62f, 0.25f, 0.12f, 0.08f, 4.1f, 0.80f, 0.6f),
    Drift(Color(0xFF1FC8B0), 0.70f, 0.25f, 0.88f, 0.20f, 0.10f, 0.11f, 1.3f, 0.75f, 0.9f),
    Drift(Color(0xFFFFB067), 0.50f, 0.75f, 0.95f, 0.15f, 0.08f, 0.14f, 3.3f, 0.55f, 1.0f),
)

/** A glass bubble: start position 0..1, radius (design units), rise speed, sway phase. */
private class Bubble(val x: Float, val y: Float, val r: Float, val speed: Float, val phase: Float)
private val bubbles = Random(7).let { r -> List(10) { Bubble(r.nextFloat(), r.nextFloat(), 18f + r.nextFloat() * 56f, 5f + r.nextFloat() * 10f, r.nextFloat() * 6f) } }

private fun DrawScope.liquid(t: Float, tilt: Offset) {
    drawRect(Brush.linearGradient(listOf(Color(0xFF170F30), Color(0xFF0B2233)), Offset.Zero, Offset(size.width * 0.4f, size.height)))
    liquidDrifts.forEach { drift(it, t, tilt) }
    // Floating glass bubbles: rise slowly, sway, and catch the light on their rim.
    bubbles.forEach { b ->
        val r = b.r * u
        val span = size.height + 4 * r
        val y = ((b.y * span - t * b.speed * u) % span + span) % span - 2 * r
        val c = Offset(size.width * b.x + sin(t * 0.3f + b.phase) * 18f * u, y) + shift(tilt, 0.6f + b.r / 74f)
        drawCircle(Brush.radialGradient(0f to Color(0x30FFFFFF), 0.7f to Color(0x0FFFFFFF), 1f to Color(0x05FFFFFF), center = c + Offset(-0.3f * r, -0.35f * r), radius = r * 1.3f), r, c)
        drawCircle(Brush.linearGradient(listOf(Color(0xB3FFFFFF), Color(0x14FFFFFF), Color(0x40FFFFFF)), c - Offset(r, r), c + Offset(r, r)), r, c, style = Stroke(1.3f * u))
        drawOval(Color(0x99FFFFFF), topLeft = c + Offset(-0.55f * r, -0.62f * r), size = Size(0.38f * r, 0.2f * r))
    }
}

// ---- Daily routine: the real sky, now ----

private class SkyKey(val hour: Float, val top: Long, val mid: Long, val low: Long)
private val skyKeys = listOf(
    SkyKey(0f, 0xFF070B24, 0xFF141A44, 0xFF231F4A),
    SkyKey(5f, 0xFF10163D, 0xFF2D2A5E, 0xFF5C3B66),
    SkyKey(6.5f, 0xFF2E4C9A, 0xFFB46A82, 0xFFFFB27A),
    SkyKey(8f, 0xFF3C7BD6, 0xFF86B6EE, 0xFFFFE0B0),
    SkyKey(12f, 0xFF2D74DB, 0xFF74B0F0, 0xFFD2EBFF),
    SkyKey(16.5f, 0xFF3460B8, 0xFF8FB0E0, 0xFFFFD9A0),
    SkyKey(18.5f, 0xFF27306E, 0xFFC2607A, 0xFFFF9A5C),
    SkyKey(20f, 0xFF0E1440, 0xFF3A2C66, 0xFF7A3E62),
    SkyKey(21.5f, 0xFF070B24, 0xFF141A44, 0xFF231F4A),
    SkyKey(24f, 0xFF070B24, 0xFF141A44, 0xFF231F4A),
)

private fun skyAt(hour: Float): Triple<Color, Color, Color> {
    val h = ((hour % 24f) + 24f) % 24f
    val i = skyKeys.indexOfLast { it.hour <= h }.coerceIn(0, skyKeys.size - 2)
    val a = skyKeys[i]; val b = skyKeys[i + 1]
    val f = ((h - a.hour) / (b.hour - a.hour)).coerceIn(0f, 1f)
    return Triple(lerp(Color(a.top), Color(b.top), f), lerp(Color(a.mid), Color(b.mid), f), lerp(Color(a.low), Color(b.low), f))
}

/** A cloud: start x 0..1, height 0..1, size, drift speed. */
private class Cloud(val x: Float, val y: Float, val scale: Float, val speed: Float)
private val clouds = Random(11).let { r -> List(6) { Cloud(r.nextFloat(), 0.34f + r.nextFloat() * 0.22f, 0.7f + r.nextFloat() * 0.8f, 6f + r.nextFloat() * 10f) } }
private val puffs = listOf(Offset(0f, 0f) to 1f, Offset(-0.5f, 0.12f) to 0.75f, Offset(0.5f, 0.1f) to 0.8f, Offset(0.15f, -0.3f) to 0.7f, Offset(-0.2f, -0.2f) to 0.6f)

private fun DrawScope.sky(t: Float, tilt: Offset, hour: Float) {
    val h = ((hour % 24f) + 24f) % 24f
    val (top, mid, low) = skyAt(h)
    drawRect(Brush.verticalGradient(0f to top, 0.55f to mid, 0.85f to low, 1f to low))
    val night = when { h < 5f -> 1f; h < 6.5f -> (6.5f - h) / 1.5f; h < 19.5f -> 0f; h < 21f -> (h - 19.5f) / 1.5f; else -> 1f }
    if (night > 0f) {
        val s = shift(tilt, 0.2f)
        skyStars.forEach { st ->
            drawCircle(Color.White.copy(alpha = night * (0.35f + 0.65f * twinkle(st, t))), st.r * u, Offset(size.width * st.x, size.height * 0.62f * st.y) + s)
        }
    }
    val body = shift(tilt, 0.35f)
    if (h in 6f..19.5f) {
        val p = (h - 6f) / 13.5f
        val c = Offset(size.width * (0.1f + 0.8f * p), size.height * 0.66f - sin(p * PI.toFloat()) * size.height * 0.26f) + body
        glow(Color(0xFFFFD08A), c, 190f * u, 0.55f + 0.1f * sin(t * 0.8f))
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF6DA), Color(0xFFFFC37A)), c, 34f * u), 34f * u, c)
    } else {
        val p = (((h - 19.5f) + 24f) % 24f) / 10.5f
        val c = Offset(size.width * (0.12f + 0.76f * p), size.height * 0.62f - sin(p * PI.toFloat()) * size.height * 0.24f) + body
        glow(Color(0xFFBFD0FF), c, 140f * u, 0.35f)
        drawCircle(Color(0xFFF4F1E6), 26f * u, c)
        drawCircle(top.copy(alpha = 0.92f), 24f * u, c + Offset(11f * u, -7f * u))
    }
    // Clouds drift across and wrap around.
    val cloudColor = lerp(Color(0xFFFFFFFF), Color(0xFF8A86B8), night)
    val span = size.width + 360f * u
    clouds.forEach { cl ->
        val x = ((cl.x * span + t * cl.speed * u) % span) - 180f * u
        val c = Offset(x, size.height * cl.y) + shift(tilt, 0.5f + cl.scale * 0.3f)
        val w = 120f * u * cl.scale; val hh = 34f * u * cl.scale
        val a = 0.42f - night * 0.27f
        puffs.forEach { (o, k) -> glow(cloudColor, c + Offset(o.x * w, o.y * w * 0.6f), w * k * 0.62f, a) }
    }
    // Three hills; nearer ones move more when you tilt.
    ridge(size.height * 0.70f, 34f * u, 21, lerp(low, Color(0xFF2A1E3A), 0.55f), shift(tilt, 0.5f))
    ridge(size.height * 0.79f, 40f * u, 22, lerp(low, Color(0xFF1C1430), 0.72f), shift(tilt, 0.9f))
    ridge(size.height * 0.88f, 30f * u, 23, lerp(low, Color(0xFF120D20), 0.86f), shift(tilt, 1.4f))
}

// ---- Focus: a quiet, turning starfield ----

private fun DrawScope.cosmos(t: Float, tilt: Offset) {
    drawRect(Color.Black)
    val breathe = 1f + 0.12f * sin(t * 0.35f)
    drift(Drift(Color(0xFF5A3BEA), 0.75f, 0.28f, 0.30f, 0.12f, 0.08f, 0.09f, 0f, 0.70f * breathe, 1.2f), t, tilt)
    drift(Drift(Color(0xFF0E8FB8), 0.60f, 0.78f, 0.50f, 0.14f, 0.10f, 0.07f, 2f, 0.62f, 1.5f), t, tilt)
    drift(Drift(Color(0xFFB0309E), 0.60f, 0.40f, 0.78f, 0.12f, 0.08f, 0.08f, 4f, 0.60f * breathe, 1.3f), t, tilt)
    drift(Drift(Color(0xFFFF8A5B), 0.25f, 0.62f, 0.66f, 0.08f, 0.06f, 0.06f, 1f, 0.30f, 1.4f), t, tilt)
    val center = Offset(size.width / 2, size.height * 0.45f)
    val angle = t * 0.02f
    val ca = cos(angle); val sa = sin(angle)
    spaceStars.forEach { st ->
        val dx = (st.x - 0.5f) * size.height * 1.3f; val dy = (st.y - 0.5f) * size.height * 1.3f
        val p = center + Offset(dx * ca - dy * sa, dx * sa + dy * ca) + shift(tilt, 0.2f + st.r / 1.7f)
        if (p.x < -4 || p.y < -4 || p.x > size.width + 4 || p.y > size.height + 4) return@forEach
        drawCircle(Color(0xFFE8ECFF).copy(alpha = 0.3f + 0.6f * twinkle(st, t)), st.r * u, p)
        // The brightest few get a soft glow and a cross flare.
        if (st.r > 1.62f) {
            val a = 0.4f + 0.5f * twinkle(st, t, 0.5f)
            glow(Color(0xFFCFD8FF), p, 10f * u, a * 0.7f)
            drawLine(Color.White.copy(alpha = a * 0.6f), p - Offset(9f * u, 0f), p + Offset(9f * u, 0f), 0.8f * u)
            drawLine(Color.White.copy(alpha = a * 0.6f), p - Offset(0f, 9f * u), p + Offset(0f, 9f * u), 0.8f * u)
        }
    }
}

// ---- Sleep: warm moonlight and slow mist ----

private val mist = Random(13).let { r -> List(9) { Cloud(r.nextFloat(), 0.45f + r.nextFloat() * 0.4f, 0.5f + r.nextFloat() * 0.6f, 4f + r.nextFloat() * 7f) } }

private fun DrawScope.moonlit(t: Float, tilt: Offset) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0B0706), Color(0xFF1A100C), Color(0xFF120A08))))
    val s = shift(tilt, 0.2f)
    warmStars.forEach { st ->
        drawCircle(Color(0xFFFFE2B8).copy(alpha = 0.15f + 0.45f * twinkle(st, t, 0.6f)), st.r * 0.9f * u, Offset(size.width * st.x, size.height * 0.55f * st.y) + s)
    }
    val moon = Offset(size.width * 0.84f, size.height * 0.12f) + shift(tilt, 0.4f)
    glow(Color(0xFFFFB36B), moon, size.width * 0.6f, 0.22f + 0.04f * sin(t * 0.5f))
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF1D6), Color(0xFFF2D2A0)), moon, 28f * u), 28f * u, moon)
    val span = size.width + 400f * u
    mist.forEach { m ->
        val x = ((m.x * span + t * m.speed * u) % span) - 200f * u
        glow(Color(0xFFF2C9A0), Offset(x, size.height * m.y) + shift(tilt, 0.7f), 160f * u * m.scale, 0.10f)
    }
    ridge(size.height * 0.80f, 26f * u, 31, Color(0xFF1C120D), shift(tilt, 0.8f))
    ridge(size.height * 0.88f, 20f * u, 32, Color(0xFF110A07), shift(tilt, 1.3f))
}

// ---- Lounge: drifting amber bokeh ----

private class Light(val x: Float, val y: Float, val r: Float, val phase: Float, val speed: Float, val color: Color)
private val bokeh = Random(21).let { r ->
    val colors = listOf(Color(0xFFFFB067), Color(0xFFFF8A3D), Color(0xFFFFE3B0), Color(0xFFFFC98A))
    List(24) { Light(r.nextFloat(), r.nextFloat(), 18f + r.nextFloat() * 90f, r.nextFloat() * 6f, 0.05f + r.nextFloat() * 0.08f, colors[r.nextInt(colors.size)]) }
}

private fun DrawScope.embers(t: Float, tilt: Offset) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF1C110A), Color(0xFF2E1B10), Color(0xFF120C09))))
    glow(Color(0xFFFF9A4A), Offset(size.width * (0.25f + 0.08f * sin(t * 0.1f)), size.height * 0.2f) + shift(tilt, 0.3f), size.width * 0.8f, 0.45f)
    glow(Color(0xFFB0553A), Offset(size.width * 0.85f, size.height * (0.65f + 0.05f * sin(t * 0.13f))) + shift(tilt, 0.4f), size.width * 0.7f, 0.4f)
    bokeh.forEach { b ->
        val r = b.r * u
        val c = Offset(size.width * b.x + sin(t * b.speed + b.phase) * 50f * u, size.height * b.y + cos(t * b.speed * 0.7f + b.phase) * 40f * u) + shift(tilt, 0.4f + b.r / 90f)
        val a = 0.14f + 0.16f * (0.5f + 0.5f * sin(t * b.speed * 3f + b.phase * 2f))
        drawCircle(Brush.radialGradient(0f to b.color.copy(alpha = a), 0.78f to b.color.copy(alpha = a * 0.85f), 1f to b.color.copy(alpha = 0f), center = c, radius = r), r, c)
    }
}

// ---- Home: golden hour over hills, the windows of homes lighting up, fireflies ----

private val homeLights = Random(41).let { r -> List(26) { Star(r.nextFloat(), r.nextFloat(), 1.2f + r.nextFloat() * 1.6f, r.nextFloat() * 6f, 0.2f + r.nextFloat() * 0.5f) } }
private val fireflies = Random(43).let { r -> List(28) { Star(r.nextFloat(), 0.45f + r.nextFloat() * 0.5f, 1.2f + r.nextFloat() * 1.8f, r.nextFloat() * 6f, 0.4f + r.nextFloat() * 1.2f) } }
private val duskClouds = Random(47).let { r -> List(5) { Cloud(r.nextFloat(), 0.30f + r.nextFloat() * 0.2f, 0.8f + r.nextFloat() * 0.9f, 3f + r.nextFloat() * 5f) } }

/** Home's sky at one hour: five sky stops (top to horizon), three hills (far to near), and how much is lit or shining. */
private class HomeKey(
    val hour: Float, val sky: List<Long>, val hills: List<Long>,
    val windows: Float, val flies: Float, val stars: Float, val warm: Float,
)
private val homeKeys = listOf(
    HomeKey(0f, listOf(0xFF060A1F, 0xFF0E1636, 0xFF18204A, 0xFF242754, 0xFF34305C), listOf(0xFF1E2244, 0xFF151833, 0xFF0B0C1E), 1f, 0.8f, 1f, 0f),
    HomeKey(5f, listOf(0xFF0A1030, 0xFF1A2050, 0xFF2D2A5E, 0xFF4A3466, 0xFF6A4470), listOf(0xFF2A2A52, 0xFF1C1C3C, 0xFF0F0F24), 0.8f, 0.2f, 0.9f, 0.3f),
    HomeKey(6.5f, listOf(0xFF1E2A5A, 0xFF4A4C86, 0xFFB46A82, 0xFFF59A7A, 0xFFFFC890), listOf(0xFF6A4A78, 0xFF483556, 0xFF261A30), 0.5f, 0f, 0.25f, 1f),
    HomeKey(9f, listOf(0xFF3A78C8, 0xFF6EA2DC, 0xFFA8CBEB, 0xFFF2DDB8, 0xFFFFE6BE), listOf(0xFF7E98B2, 0xFF4F7A62, 0xFF2E4A38), 0f, 0f, 0f, 0.35f),
    HomeKey(13f, listOf(0xFF2D6FD0, 0xFF5E9BE6, 0xFF93C2F2, 0xFFC9E3FA, 0xFFE4F1FF), listOf(0xFF86A6C2, 0xFF4E8262, 0xFF2C5038), 0f, 0f, 0f, 0f),
    HomeKey(16.5f, listOf(0xFF3460B8, 0xFF7FA0D8, 0xFFE0B49A, 0xFFFFC890, 0xFFFFDDA0), listOf(0xFF9A7E8E, 0xFF6A5A5A, 0xFF3A2E30), 0.1f, 0f, 0f, 0.7f),
    HomeKey(18.5f, listOf(0xFF241233, 0xFF5B2550, 0xFFB4506A, 0xFFF58A62, 0xFFFFC27E), listOf(0xFF7A3550, 0xFF4A2040, 0xFF26122A), 0.8f, 1f, 0.35f, 1f),
    HomeKey(20f, listOf(0xFF0E1440, 0xFF2A2458, 0xFF5E3460, 0xFF9A4A5E, 0xFFC2685E), listOf(0xFF3E2648, 0xFF281A36, 0xFF140C1E), 1f, 1f, 0.8f, 0.6f),
    HomeKey(21.5f, listOf(0xFF060A1F, 0xFF0E1636, 0xFF18204A, 0xFF242754, 0xFF34305C), listOf(0xFF1E2244, 0xFF151833, 0xFF0B0C1E), 1f, 0.8f, 1f, 0f),
    HomeKey(24f, listOf(0xFF060A1F, 0xFF0E1636, 0xFF18204A, 0xFF242754, 0xFF34305C), listOf(0xFF1E2244, 0xFF151833, 0xFF0B0C1E), 1f, 0.8f, 1f, 0f),
)

/** Home's sky blended between the two nearest hours. */
private class HomeSky(val sky: List<Color>, val hills: List<Color>, val windows: Float, val flies: Float, val stars: Float, val warm: Float)
private fun homeSkyAt(hour: Float): HomeSky {
    val h = ((hour % 24f) + 24f) % 24f
    val i = homeKeys.indexOfLast { it.hour <= h }.coerceIn(0, homeKeys.size - 2)
    val a = homeKeys[i]; val b = homeKeys[i + 1]
    val f = ((h - a.hour) / (b.hour - a.hour)).coerceIn(0f, 1f)
    fun mix(x: List<Long>, y: List<Long>) = x.indices.map { lerp(Color(x[it]), Color(y[it]), f) }
    fun mix(x: Float, y: Float) = x + (y - x) * f
    return HomeSky(mix(a.sky, b.sky), mix(a.hills, b.hills), mix(a.windows, b.windows), mix(a.flies, b.flies), mix(a.stars, b.stars), mix(a.warm, b.warm))
}

private fun DrawScope.hearth(t: Float, tilt: Offset, hour: Float) {
    val h = ((hour % 24f) + 24f) % 24f
    val k = homeSkyAt(h)
    drawRect(Brush.verticalGradient(0f to k.sky[0], 0.30f to k.sky[1], 0.50f to k.sky[2], 0.64f to k.sky[3], 0.74f to k.sky[4], 1f to k.sky[4]))
    // Stars come out as it gets dark; at golden hour only the first few, high up.
    val s = shift(tilt, 0.15f)
    if (k.stars > 0f) warmStars.forEach { st ->
        drawCircle(Color(0xFFFFF0DC).copy(alpha = k.stars * (0.15f + 0.6f * twinkle(st, t, 0.5f)) * (1f - st.y * 0.6f)), st.r * 0.8f * u, Offset(size.width * st.x, size.height * 0.5f * st.y) + s)
    }
    // The sun crosses the sky by day, low and warm at the edges of the day, high and white at noon; the moon by night.
    val body = shift(tilt, 0.3f)
    if (h in 5.8f..19.8f) {
        val p = ((h - 5.8f) / 14f).coerceIn(0f, 1f)
        val high = sin(p * PI.toFloat())
        val sun = Offset(size.width * (0.12f + 0.76f * p), size.height * (0.68f - 0.48f * high)) + body
        val warmSun = lerp(Color(0xFFFFF6E0), Color(0xFFFFB061), k.warm)
        glow(warmSun, sun, size.width * (0.55f + 0.4f * k.warm), (0.35f + 0.25f * k.warm) + 0.06f * sin(t * 0.4f))
        glow(lerp(Color(0xFFFFFFFF), Color(0xFFFFE2A8), k.warm), sun, 90f * u, 0.85f)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFFBF0), lerp(Color(0xFFFFF0C8), Color(0xFFFFC77A), k.warm)), sun, 40f * u), 40f * u, sun)
    } else {
        val moon = Offset(size.width * 0.74f, size.height * 0.2f) + body
        glow(Color(0xFFDDE4FF), moon, 120f * u, 0.35f)
        drawCircle(Color(0xFFF2F0E6), 26f * u, moon)
        drawCircle(k.sky[1].copy(alpha = 0.5f), 22f * u, moon + Offset(9f * u, -6f * u))
    }
    // Long, soft clouds catching the light: white by day, glowing at the edges of the day, faint at night.
    val span = size.width + 440f * u
    val cloud = lerp(Color(0xFFFFFFFF), Color(0xFFFFB38A), k.warm)
    val cloudAlpha = 0.16f * (1f - 0.7f * k.stars)
    duskClouds.forEach { cl ->
        val x = ((cl.x * span + t * cl.speed * u) % span) - 220f * u
        val c = Offset(x, size.height * cl.y) + shift(tilt, 0.5f)
        for (j in -2..2) glow(cloud, c + Offset(j * 46f * u * cl.scale, (j * j) * 3f * u), 70f * u * cl.scale, cloudAlpha)
    }
    // Hills, far to near, with the lit windows of homes scattered on them once the day goes.
    val far = shift(tilt, 0.5f); val mid = shift(tilt, 0.9f); val near = shift(tilt, 1.4f)
    ridge(size.height * 0.70f, 26f * u, 51, k.hills[0], far)
    if (k.windows > 0f) homeLights.take(12).forEach { l -> window(l, t, Offset(size.width * l.x, size.height * (0.73f + 0.05f * l.y)) + far, 0.8f, k.windows) }
    ridge(size.height * 0.78f, 34f * u, 52, k.hills[1], mid)
    if (k.windows > 0f) homeLights.drop(12).forEach { l -> window(l, t, Offset(size.width * l.x, size.height * (0.82f + 0.06f * l.y)) + mid, 1.1f, k.windows) }
    ridge(size.height * 0.88f, 24f * u, 53, k.hills[2], near)
    // Fireflies wander and blink in front of everything, from golden hour into the night.
    if (k.flies > 0f) fireflies.forEach { f ->
        val p = Offset(
            size.width * f.x + sin(t * f.speed * 0.3f + f.phase) * 40f * u,
            size.height * f.y + cos(t * f.speed * 0.23f + f.phase * 1.7f) * 30f * u,
        ) + shift(tilt, 1.6f)
        val a = (0.5f + 0.5f * sin(t * f.speed + f.phase)).let { it * it } * k.flies
        glow(Color(0xFFFFD36B), p, 12f * u * f.r, 0.5f * a)
        drawCircle(Color(0xFFFFF2C2).copy(alpha = (0.3f + 0.7f * a) * k.flies), f.r * u, p)
    }
}

/** A small warm window, glowing a little brighter now and then. */
private fun DrawScope.window(l: Star, t: Float, at: Offset, scale: Float, lit: Float = 1f) {
    val a = (0.65f + 0.35f * twinkle(l, t, 0.15f)) * lit
    glow(Color(0xFFFFB45C), at, 14f * u * scale, 0.45f * a)
    val w = 3.2f * u * scale * l.r; val h = 2.6f * u * scale * l.r
    drawRect(Color(0xFFFFE0A0).copy(alpha = a), at - Offset(w / 2, h / 2), Size(w, h))
}
