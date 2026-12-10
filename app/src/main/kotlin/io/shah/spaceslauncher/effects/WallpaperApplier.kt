package io.shah.spaceslauncher.effects

import io.shah.spaceslauncher.ui.theme.frost.drawLoungeArt
import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import io.shah.spaceslauncher.model.Space
import io.shah.spaceslauncher.model.ThemeId
import io.shah.spaceslauncher.model.WallpaperSpec
import io.shah.spaceslauncher.ui.theme.art.ArtGenerator
import io.shah.spaceslauncher.ui.theme.art.ArtTheme
import io.shah.spaceslauncher.ui.theme.glass.drawGlassArt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar

/** Sets the home and lock wallpaper for a Space; skips the write when nothing changed. */
class WallpaperApplier(
    context: Context,
    private val dispatcher: kotlinx.coroutines.CoroutineDispatcher = Dispatchers.Default,
    private val write: ((Bitmap) -> Unit)? = null,
) {
    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("fx", Context.MODE_PRIVATE)
    private val dir = File(app.filesDir, "wallpapers")

    suspend fun apply(space: Space) = withContext(dispatcher) {
        val key = sourceKey(space)
        if (prefs.getString(LAST, null) == key) return@withContext
        val bitmap = when (val w = space.wallpaper) {
            is WallpaperSpec.Photo -> WallpaperFiles.decodeForScreen(app, ImageDecoder.createSource(File(dir, w.fileName))) ?: return@withContext
            WallpaperSpec.ThemeArt -> renderArt(space).asAndroidBitmap()
        }
        (write ?: { writeBoth(WallpaperManager.getInstance(app), it) })(bitmap)
        prefs.edit().putString(LAST, key).apply()
    }

    /** The photo to show behind the home screen, or null when the theme draws its own art. Call off the main thread. */
    fun currentBitmap(space: Space): ImageBitmap? = (space.wallpaper as? WallpaperSpec.Photo)
        ?.let { WallpaperFiles.decodeForScreen(app, ImageDecoder.createSource(File(dir, it.fileName)))?.asImageBitmap() }

    private fun sourceKey(space: Space): String = when (val w = space.wallpaper) {
        is WallpaperSpec.Photo -> File(dir, w.fileName).let { "photo:${it.name}:${it.length()}:${it.lastModified()}" }
        WallpaperSpec.ThemeArt -> "art:${space.theme}:${space.id}:" +
            if (space.theme == ThemeId.ART) ArtGenerator.palette(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)).hashCode() else 0
    }

    private fun renderArt(space: Space): ImageBitmap {
        val m = app.resources.displayMetrics
        val w = m.widthPixels.coerceAtLeast(1); val h = m.heightPixels.coerceAtLeast(1)
        val image = ImageBitmap(w, h)
        CanvasDrawScope().draw(Density(m.density), LayoutDirection.Ltr, Canvas(image), Size(w.toFloat(), h.toFloat())) {
            when (space.theme) {
                ThemeId.GLASS -> drawGlassArt()
                ThemeId.FROST -> drawLoungeArt()
                ThemeId.ART -> ArtGenerator.draw(this, ArtGenerator.palette(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)), ArtTheme.seedFor(space.id))
                ThemeId.BLACK -> drawRect(Color.Black)
                ThemeId.NIGHT -> drawRect(Color(0xFF0B0706))
                ThemeId.MONO -> drawRect(Brush.verticalGradient(listOf(Color(0xFFE9E7E2), Color(0xFFD8D5CE))))
            }
        }
        return image
    }

    companion object {
        private const val LAST = "lastWallpaper"

        fun writeBoth(wm: WallpaperManager, bitmap: Bitmap) {
            wm.setBitmap(bitmap, null, true, WallpaperManager.FLAG_SYSTEM)
            wm.setBitmap(bitmap, null, true, WallpaperManager.FLAG_LOCK)
        }
    }
}
