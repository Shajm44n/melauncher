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
}
