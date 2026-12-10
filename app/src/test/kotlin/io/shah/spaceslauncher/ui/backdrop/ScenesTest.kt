package io.shah.spaceslauncher.ui.backdrop

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import io.shah.spaceslauncher.model.ThemeId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScenesTest {
    private val w = 412; private val h = 884

    private fun render(scene: Scene, t: Float, tilt: Offset = Offset.Zero, hour: Float = 19.5f): ImageBitmap {
        val image = ImageBitmap(w, h)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(w.toFloat(), h.toFloat())) {
            drawScene(scene, t, tilt, hour)
        }
        return image
    }

    /** Share of sampled pixels that differ noticeably between two frames. */
    private fun changed(a: ImageBitmap, b: ImageBitmap): Float {
        val pa = a.toPixelMap(); val pb = b.toPixelMap()
        var n = 0; var diff = 0
        for (y in 0 until h step 8) for (x in 0 until w step 8) {
            n++
            val ca = pa[x, y]; val cb = pb[x, y]
            if (kotlin.math.abs(ca.red - cb.red) + kotlin.math.abs(ca.green - cb.green) + kotlin.math.abs(ca.blue - cb.blue) > 0.03f) diff++
        }
        return diff.toFloat() / n
    }

    @Test fun everySceneMovesOverTime() {
        Scene.entries.forEach { s ->
            val share = changed(render(s, 0f), render(s, 6f))
            assertTrue("$s barely moves: $share", share > 0.05f)
        }
    }

    @Test fun everySceneShiftsWithTilt() {
        Scene.entries.forEach { s ->
            val share = changed(render(s, 2f), render(s, 2f, Offset(1f, 0f)))
            assertTrue("$s ignores tilt: $share", share > 0.05f)
        }
    }

    @Test fun skyFollowsTheTimeOfDay() {
        val share = changed(render(Scene.SKY, 0f, hour = 13f), render(Scene.SKY, 0f, hour = 23f))
        assertTrue("noon and night look alike: $share", share > 0.5f)
    }

    /** Home's sky (which Work borrows) follows the hour: a bright day and a starry night don't look alike. */
    @Test fun homesSkyFollowsTheHour() {
        val share = changed(render(Scene.HEARTH, 0f, hour = 13f), render(Scene.HEARTH, 0f, hour = 23f))
        assertTrue("noon and night look alike: $share", share > 0.5f)
        val dawnDusk = changed(render(Scene.HEARTH, 0f, hour = 7f), render(Scene.HEARTH, 0f, hour = 13f))
        assertTrue("dawn and noon look alike: $dawnDusk", dawnDusk > 0.3f)
    }

    @Test fun workDrawsHomesSky() {
        val work = io.shah.spaceslauncher.model.Presets.builtIn().first { it.id == "work" }
        assertEquals(Scene.HEARTH, sceneFor(work))
        assertEquals(Scene.HOLO, sceneFor(work.copy(drawnSky = false)))
        assertEquals(Scene.LIQUID, sceneFor(work.copy(theme = ThemeId.GLASS)))
    }

    @Test fun eachThemeHasItsScene() {
        assertEquals(
            mapOf(ThemeId.MONO to Scene.HOLO, ThemeId.GLASS to Scene.LIQUID, ThemeId.ART to Scene.SKY, ThemeId.BLACK to Scene.COSMOS,
                ThemeId.NIGHT to Scene.MOONLIT, ThemeId.FROST to Scene.EMBERS, ThemeId.HEARTH to Scene.HEARTH),
            ThemeId.entries.associateWith(::sceneFor),
        )
    }

    @Test fun preview() {
        Scene.entries.forEach { s ->
            val img = render(s, 3f)
            val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
            val px = img.toPixelMap()
            for (y in 0 until h) for (x in 0 until w) bmp.setPixel(x, y, px[x, y].let { android.graphics.Color.argb((it.alpha * 255).toInt(), (it.red * 255).toInt(), (it.green * 255).toInt(), (it.blue * 255).toInt()) })
            java.io.File("build/outputs/roborazzi").mkdirs()
            java.io.FileOutputStream("build/outputs/roborazzi/scene_${s.name.lowercase()}.png").use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
