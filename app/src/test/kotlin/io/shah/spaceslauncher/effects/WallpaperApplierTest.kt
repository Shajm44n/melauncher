package io.shah.spaceslauncher.effects

import android.app.WallpaperManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.shah.spaceslauncher.model.Presets
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-mdpi")
class WallpaperApplierTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val wm = WallpaperManager.getInstance(context)
    private val routine = Presets.builtIn().first { it.id == "routine" }
    private val work = Presets.builtIn().first { it.id == "work" }

    @Test fun wallpaperSetsHomeAndLock() = runTest {
        WallpaperApplier(context).apply(routine)
        assertNotNull(shadowOf(wm).getBitmap(WallpaperManager.FLAG_SYSTEM))
        assertNotNull(shadowOf(wm).getBitmap(WallpaperManager.FLAG_LOCK))
    }

    @Test fun wallpaperSkipsWhenUnchanged() = runTest {
        var writes = 0
        val applier = WallpaperApplier(context, write = { bmp -> writes++; WallpaperApplier.writeBoth(wm, bmp) })
        applier.apply(routine)
        applier.apply(routine)
        assertEquals(1, writes)
        applier.apply(work)
        assertEquals(2, writes)
    }

    /** A Home Space with photos puts its first photo on the lock screen, not the drawn scene. */
    @Test fun homePhotosGoOnTheLockScreen() = runTest {
        val dir = java.io.File(context.filesDir, "wallpapers").apply { mkdirs() }
        val bmp = android.graphics.Bitmap.createBitmap(40, 80, android.graphics.Bitmap.Config.ARGB_8888).apply { eraseColor(android.graphics.Color.RED) }
        java.io.File(dir, "first.jpg").outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 95, it) }
        val home = Presets.builtIn().first { it.id == "family" }.copy(photos = listOf("first.jpg", "second.jpg"))
        var written: android.graphics.Bitmap? = null
        WallpaperApplier(context, write = { written = it }).apply(home)
        val px = written!!.getPixel(written!!.width / 2, written!!.height / 2)
        assertEquals(true, android.graphics.Color.red(px) > 200 && android.graphics.Color.green(px) < 60)
    }

    /** Work's lock screen is a still of the same sky as its home, so it is redrawn when the hour changes, not before. */
    @Test fun worksLockScreenFollowsTheHour() = runTest {
        var hour = 13f
        val written = mutableListOf<android.graphics.Bitmap>()
        val applier = WallpaperApplier(context, write = { written += it }, hourNow = { hour })
        applier.apply(work)
        hour = 13.5f; applier.apply(work)
        assertEquals(1, written.size)
        hour = 23f; applier.apply(work)
        assertEquals(2, written.size)
        val top = { b: android.graphics.Bitmap -> b.getPixel(b.width / 2, b.height / 10) }
        assertEquals(true, top(written[0]) != top(written[1]))
    }

    /** Home's lock screen moves on to the next real photo when the part of the day changes. */
    @Test fun homesLockScreenFollowsThePartOfTheDay() = runTest {
        var hour = 8f
        var writes = 0
        val applier = WallpaperApplier(context, write = { writes++ }, hourNow = { hour })
        val home = Presets.builtIn().first { it.id == "family" }
        applier.apply(home)
        hour = 10.5f; applier.apply(home)
        assertEquals(1, writes)
        hour = 12f; applier.apply(home)
        assertEquals(2, writes)
    }
}
