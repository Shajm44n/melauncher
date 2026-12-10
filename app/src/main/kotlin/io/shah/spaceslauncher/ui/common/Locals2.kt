package io.shah.spaceslauncher.ui.common

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap

/** The current Space's photo wallpaper, or null when it uses theme art. */
val LocalWallpaper = compositionLocalOf<ImageBitmap?> { null }

/** Loads a stored photo by file name: screen-sized for home, small for the editor. Off the main thread. */
fun interface PhotoLoader {
    suspend fun load(name: String, thumb: Boolean): ImageBitmap?
}

/** null where nothing can load photos (then photo spots stay empty). */
val LocalPhotoLoader = compositionLocalOf<PhotoLoader?> { null }
