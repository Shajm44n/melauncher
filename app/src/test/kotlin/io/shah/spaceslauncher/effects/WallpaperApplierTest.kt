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

    /** Work's lock screen shows the same real photo for the time of day as its home. */
    @Test fun workPutsTheTimeOfDayPhotoOnTheLockScreen() = runTest {
        val work = Presets.builtIn().first { it.id == "work" }
        var written: android.graphics.Bitmap? = null
        WallpaperApplier(context, write = { written = it }).apply(work)
        val c = java.util.Calendar.getInstance()
        val expected = io.shah.spaceslauncher.ui.backdrop.timePhotoFor(work, c.get(java.util.Calendar.HOUR_OF_DAY) + c.get(java.util.Calendar.MINUTE) / 60f)!!
        val photo = WallpaperFiles.load(context, expected, thumb = false)!!
        assertEquals(photo.width, written!!.width)
        assertEquals(photo.getPixel(photo.width / 2, photo.height / 3), written!!.getPixel(written!!.width / 2, written!!.height / 3))
    }
}
