package io.shah.spaceslauncher.effects

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import io.shah.spaceslauncher.model.Space
import io.shah.spaceslauncher.model.ThemeId
import io.shah.spaceslauncher.model.WallpaperSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar
import io.shah.spaceslauncher.ui.backdrop.drawScene
import io.shah.spaceslauncher.ui.backdrop.sceneFor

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
            // A Space with photos of its people puts the first one on the lock screen.
            WallpaperSpec.ThemeArt -> firstPhoto(space)?.let { WallpaperFiles.decodeForScreen(app, ImageDecoder.createSource(it)) }
                ?: timePhoto(space)?.let { WallpaperFiles.load(app, it, thumb = false) }
                ?: renderArt(space).asAndroidBitmap()
        }
        (write ?: { writeBoth(WallpaperManager.getInstance(app), it) })(bitmap)
        prefs.edit().putString(LAST, key).apply()
    }

    /** The photo to show behind the home screen, or null when the theme draws its own art. Call off the main thread. */
    fun currentBitmap(space: Space): ImageBitmap? = (space.wallpaper as? WallpaperSpec.Photo)
        ?.let { WallpaperFiles.decodeForScreen(app, ImageDecoder.createSource(File(dir, it.fileName)))?.asImageBitmap() }

    private fun sourceKey(space: Space): String = when (val w = space.wallpaper) {
        is WallpaperSpec.Photo -> File(dir, w.fileName).let { "photo:${it.name}:${it.length()}:${it.lastModified()}" }
        WallpaperSpec.ThemeArt -> firstPhoto(space)?.let { "photo:${it.name}:${it.length()}:${it.lastModified()}" } ?: timePhoto(space) ?: "art:${space.theme}:${space.id}:" +
            if (space.theme == ThemeId.ART) Calendar.getInstance().get(Calendar.HOUR_OF_DAY) else 0
    }

    private fun firstPhoto(space: Space): File? = space.photos.firstOrNull()?.let { File(dir, it) }?.takeIf { it.isFile }

    /** Home's real photo for the time of day, while it has none of its own. */
    private fun timePhoto(space: Space): String? {
        if (space.theme != ThemeId.HEARTH || !space.timePhotos || space.photos.isNotEmpty()) return null
        val c = Calendar.getInstance()
        return io.shah.spaceslauncher.ui.backdrop.TimeOfDay.at(c.get(Calendar.HOUR_OF_DAY) + c.get(Calendar.MINUTE) / 60f).photo
    }

    private fun renderArt(space: Space): ImageBitmap {
        val m = app.resources.displayMetrics
        val w = m.widthPixels.coerceAtLeast(1); val h = m.heightPixels.coerceAtLeast(1)
        val image = ImageBitmap(w, h)
        CanvasDrawScope().draw(Density(m.density), LayoutDirection.Ltr, Canvas(image), Size(w.toFloat(), h.toFloat())) {
            // The lock screen gets a still of the same scene the home screen shows.
            val hour = Calendar.getInstance().let { it.get(Calendar.HOUR_OF_DAY) + it.get(Calendar.MINUTE) / 60f }
            drawScene(sceneFor(space.theme), 0f, androidx.compose.ui.geometry.Offset.Zero, hour)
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
