package io.shah.spaceslauncher.apps

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import io.shah.spaceslauncher.model.Role
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class IconStyle { MONO_LINE, FULL }

/** A line glyph (drawn by the theme in its own ink) or a bitmap. */
sealed interface AppIcon {
    data class Glyph(val vector: ImageVector) : AppIcon
    data class Image(val bitmap: ImageBitmap) : AppIcon
}

@Suppress("DEPRECATION")
fun roleGlyph(role: Role): ImageVector = when (role) {
    Role.PHONE -> Icons.Outlined.Call
    Role.MESSAGES -> Icons.Outlined.Sms
    Role.CAMERA -> Icons.Outlined.PhotoCamera
    Role.MAIL -> Icons.Outlined.Mail
    Role.CALENDAR -> Icons.Outlined.CalendarMonth
    Role.CHAT -> Icons.Outlined.ChatBubbleOutline
    Role.DOCS -> Icons.Outlined.Description
    Role.PHOTOS -> Icons.Outlined.Photo
    Role.VIDEO_CALL -> Icons.Outlined.Videocam
    Role.ALARM -> Icons.Outlined.Alarm
    Role.TIMER -> Icons.Outlined.Timer
    Role.FITNESS -> Icons.Outlined.FitnessCenter
    Role.MUSIC -> Icons.Outlined.MusicNote
    Role.NEWS -> Icons.Outlined.Article
    Role.AUDIOBOOK -> Icons.Outlined.Headphones
    Role.BROWSER -> Icons.Outlined.Language
    Role.MAPS -> Icons.Outlined.Map
    Role.WALLET -> Icons.Outlined.AccountBalanceWallet
    Role.TRANSLATE -> Icons.Outlined.Translate
}

/**
 * MONO_LINE: role glyph for role apps, else the Android 13+ monochrome layer, else the full
 * icon in greyscale. FULL: the app's own icon.
 */
class IconLoader(
    private val drawables: (InstalledApp) -> Drawable?,
    private val roleOf: (InstalledApp) -> Role?,
    /** An icon pack's drawable for an app, or null if the pack doesn't cover it. */
    private val packIcon: (pack: String, InstalledApp) -> Drawable? = { _, _ -> null },
    cacheBytes: Int = 8 * 1024 * 1024,
) {
    // Bounded by memory, not count: a few big icons must not crowd out the rest or grow the heap.
    private val cache = object : LruCache<String, AppIcon>(cacheBytes) {
        override fun sizeOf(key: String, value: AppIcon): Int = (value as? AppIcon.Image)?.let { it.bitmap.width * it.bitmap.height * 4 } ?: 1
    }

    /** With [pack], the pack's icon when it has one; otherwise the theme's icon as usual. */
    suspend fun load(app: InstalledApp, style: IconStyle, sizePx: Int, pack: String? = null): AppIcon {
        if (pack != null) {
            val key = "${app.ref}|pack:$pack|$sizePx"
            cache.get(key)?.let { return it }
            val fromPack = withContext(Dispatchers.Default) { packIcon(pack, app)?.let { AppIcon.Image(render(it, sizePx, null)) } }
            if (fromPack != null) { cache.put(key, fromPack); return fromPack }
        }
        // Role glyphs are cheap and can change (icon overrides), so they skip the cache.
        if (style == IconStyle.MONO_LINE) roleOf(app)?.let { return AppIcon.Glyph(roleGlyph(it)) }
        val key = "${app.ref}|$style|$sizePx"
        cache.get(key)?.let { return it }
        val icon = withContext(Dispatchers.Default) { make(app, style, sizePx) }
        cache.put(key, icon)
        return icon
    }

    private fun make(app: InstalledApp, style: IconStyle, size: Int): AppIcon {
        if (style == IconStyle.MONO_LINE) roleOf(app)?.let { return AppIcon.Glyph(roleGlyph(it)) }
        val d = drawables(app) ?: return AppIcon.Glyph(Icons.Outlined.Description)
        if (style == IconStyle.FULL) return AppIcon.Image(render(d, size, null))
        if (Build.VERSION.SDK_INT >= 33 && d is AdaptiveIconDrawable) {
            d.monochrome?.let { return AppIcon.Image(render(it, size, null)) }
        }
        val grey = ColorMatrix().apply { setSaturation(0f) }
        // 85% contrast around mid-grey so the greyscale icons sit quietly together.
        val c = 0.85f; val t = 128f * (1 - c)
        grey.postConcat(ColorMatrix(floatArrayOf(c, 0f, 0f, 0f, t, 0f, c, 0f, 0f, t, 0f, 0f, c, 0f, t, 0f, 0f, 0f, 1f, 0f)))
        return AppIcon.Image(render(d, size, ColorMatrixColorFilter(grey)))
    }

    private fun render(d: Drawable, size: Int, filter: ColorMatrixColorFilter?): ImageBitmap {
        val raw = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        d.setBounds(0, 0, size, size)
        d.draw(Canvas(raw))
        if (filter == null) return raw.asImageBitmap()
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        Canvas(out).drawBitmap(raw, 0f, 0f, Paint().apply { colorFilter = filter })
        raw.recycle()
        return out.asImageBitmap()
    }

    companion object {
        fun forDevice(context: Context, roleOf: (InstalledApp) -> Role?, packs: IconPacks = IconPacks(context)): IconLoader {
            val launcherApps = context.getSystemService(LauncherApps::class.java)
            val density = context.resources.displayMetrics.densityDpi
            return IconLoader(
                drawables = { app ->
                    runCatching {
                        val intent = Intent(Intent.ACTION_MAIN).setComponent(ComponentName(app.ref.pkg, app.ref.activity))
                        launcherApps.resolveActivity(intent, app.user)?.getIcon(density)
                    }.getOrNull()
                },
                roleOf = roleOf,
                packIcon = { pack, app -> packs.drawable(pack, app.ref) },
                cacheBytes = io.shah.spaceslauncher.LowRam.iconCacheBytes(io.shah.spaceslauncher.LowRam.isLite(context)),
            )
        }
    }
}
