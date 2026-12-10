package io.shah.spaceslauncher.ui.theme.art

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ArtGeneratorTest {
    @Test fun paletteBandsByHour() {
        val four = listOf(6, 12, 19, 23).map(ArtGenerator::palette)
        assertEquals(4, four.toSet().size)
        assertEquals(ArtGenerator.palette(6), ArtGenerator.palette(7))
        assertEquals(ArtGenerator.palette(23), ArtGenerator.palette(2))
    }

    private fun render(seed: Long, hour: Int): IntArray {
        val bmp = ImageBitmap(120, 240)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(bmp), Size(120f, 240f)) {
            ArtGenerator.draw(this, ArtGenerator.palette(hour), seed)
        }
        val map = bmp.toPixelMap()
        return IntArray(120 * 240) { map[it % 120, it / 120].hashCode() }
    }

    @Test fun drawIsDeterministic() {
        assertArrayEquals(render(7, 12), render(7, 12))
        assertFalse(render(7, 12).contentEquals(render(8, 12)))
        assertTrue(render(7, 12).toSet().size > 10)
    }
}
