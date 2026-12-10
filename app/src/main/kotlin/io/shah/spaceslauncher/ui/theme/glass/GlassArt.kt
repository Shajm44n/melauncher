package io.shah.spaceslauncher.ui.theme.glass

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope

/** Glass's own wallpaper: soft coral, periwinkle and teal glows on deep blue. Also rendered as the system wallpaper. */
fun DrawScope.drawGlassArt(size: Size = this.size) {
    drawRect(Brush.linearGradient(listOf(Color(0xFF2A2350), Color(0xFF123A4A)), Offset.Zero, Offset(size.width * 0.6f, size.height)))
    fun glow(c: Color, fx: Float, fy: Float, r: Float) = drawRect(
        Brush.radialGradient(listOf(c, c.copy(alpha = 0f)), Offset(size.width * fx, size.height * fy), size.width * r),
    )
    glow(Color(0xFFFF9A7A), 0.20f, 0.18f, 0.75f)
    glow(Color(0xFF7A8CFF), 0.85f, 0.38f, 0.70f)
    glow(Color(0xFF2FC6B5), 0.40f, 0.86f, 0.85f)
}
