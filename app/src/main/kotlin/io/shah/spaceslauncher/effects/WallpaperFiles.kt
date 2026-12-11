package io.shah.spaceslauncher.effects

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import io.shah.spaceslauncher.model.LauncherConfig
import io.shah.spaceslauncher.model.WallpaperSpec
import android.net.Uri
import java.io.File
import java.util.UUID

/** Copies a picked photo into app storage, upright and scaled down to just cover the screen. */
object WallpaperFiles {
    /** Names starting with this are photos bundled in the app's assets. */
    const val ASSET = "asset:"

    fun dir(context: Context) = File(context.filesDir, "wallpapers").apply { mkdirs() }

    /** The stored file name, or null if the photo can't be read. Run off the main thread. */
    fun importPhoto(context: Context, uri: Uri): String? = runCatching {
        val bitmap = decodeForScreen(context, ImageDecoder.createSource(context.contentResolver, uri)) ?: return null
        val name = "${UUID.randomUUID()}.jpg"
        File(dir(context), name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        name
    }.getOrNull()

    /** A stored photo, screen-sized or (for [thumb]) about 300 px, upright, or null. Run off the main thread. */
    fun load(context: Context, name: String, thumb: Boolean): Bitmap? {
        val source = if (name.startsWith(ASSET)) {
            ImageDecoder.createSource(context.assets, name.removePrefix(ASSET))
        } else {
            val f = File(dir(context), name)
            if (!f.isFile) return null
            ImageDecoder.createSource(f)
        }
        if (!thumb) return decodeForScreen(context, source)
        return runCatching {
            ImageDecoder.decodeBitmap(source) { d, info, _ ->
                val k = minOf(1f, 300f / minOf(info.size.width, info.size.height))
                d.setTargetSize((info.size.width * k).toInt().coerceAtLeast(1), (info.size.height * k).toInt().coerceAtLeast(1))
                d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        }.getOrNull()
    }

    /** Scale that makes a srcW × srcH image just cover dstW × dstH; never above 1. */
    fun coverScale(srcW: Int, srcH: Int, dstW: Int, dstH: Int): Float =
        minOf(1f, maxOf(dstW.toFloat() / srcW, dstH.toFloat() / srcH))

    /** Deletes photos no Space uses. Files younger than 10 minutes stay: one may be about to be used. */
    fun prune(dir: File, config: LauncherConfig, nowMs: Long = System.currentTimeMillis()) {
        val used = config.spaces.mapNotNullTo(mutableSetOf()) { (it.wallpaper as? WallpaperSpec.Photo)?.fileName } + config.spaces.flatMap { it.photos }
        dir.listFiles()?.forEach { f ->
            if (f.isFile && f.name !in used && nowMs - f.lastModified() > 10 * 60_000) f.delete()
        }
    }

    /** Decodes [source] scaled to cover the screen, upright (EXIF rotation applied), or null. */
    fun decodeForScreen(context: Context, source: ImageDecoder.Source): Bitmap? = runCatching {
        val m = context.resources.displayMetrics
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val scale = coverScale(info.size.width, info.size.height, m.widthPixels, m.heightPixels)
            decoder.setTargetSize((info.size.width * scale).toInt().coerceAtLeast(1), (info.size.height * scale).toInt().coerceAtLeast(1))
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            // Low-memory phones: let the decoder pick a lighter pixel format.
            if (io.shah.spaceslauncher.LowRam.isLite(context)) decoder.memorySizePolicy = ImageDecoder.MEMORY_POLICY_LOW_RAM
        }
    }.getOrNull()
}
