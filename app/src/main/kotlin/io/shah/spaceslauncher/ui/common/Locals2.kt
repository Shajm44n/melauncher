package io.shah.spaceslauncher.ui.common

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap

/** The current Space's photo wallpaper, or null when it uses theme art. */
val LocalWallpaper = compositionLocalOf<ImageBitmap?> { null }
