package io.shah.spaceslauncher.effects

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.util.UUID

/** Copies a picked photo into app storage, scaled down to at most twice the screen size. */
object WallpaperFiles {
    fun dir(context: Context) = File(context.filesDir, "wallpapers").apply { mkdirs() }

    /** The stored file name, or null if the photo can't be read. */
    fun importPhoto(context: Context, uri: Uri): String? = runCatching {
        val m = context.resources.displayMetrics
        val maxW = m.widthPixels * 2
        val maxH = m.heightPixels * 2
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxW || bounds.outHeight / (sample * 2) >= maxH) sample *= 2
        val bitmap = context.contentResolver.openInputStream(uri)!!.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null
        val name = "${UUID.randomUUID()}.jpg"
        File(dir(context), name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        name
    }.getOrNull()
}
