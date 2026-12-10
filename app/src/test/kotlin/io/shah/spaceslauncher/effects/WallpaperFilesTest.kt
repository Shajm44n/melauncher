package io.shah.spaceslauncher.effects

import io.shah.spaceslauncher.model.Presets
import io.shah.spaceslauncher.model.ThemeId
import io.shah.spaceslauncher.model.WallpaperSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class WallpaperFilesTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test fun photosScaleDownToCoverTheScreenNeverUp() {
        // A 12.5 MP camera photo on a 1440 x 3088 screen: just enough to cover the screen.
        assertEquals(3088f / 4080f, WallpaperFiles.coverScale(3060, 4080, 1440, 3088), 0.001f)
        assertEquals(1f, WallpaperFiles.coverScale(4080, 3060, 1440, 3088), 0f) // a landscape photo is already short enough
        assertEquals(1f, WallpaperFiles.coverScale(800, 600, 1440, 3088), 0f)
    }

    @Test fun pruneDeletesOnlyOldUnusedPhotos() {
        val used = tmp.newFile("used.jpg"); val old = tmp.newFile("old.jpg"); val fresh = tmp.newFile("fresh.jpg")
        val now = 10_000_000L
        used.setLastModified(now - 3_600_000); old.setLastModified(now - 3_600_000); fresh.setLastModified(now - 1_000)
        val c = Presets.initialConfig(setOf("work"), ThemeId.GLASS).let { c -> c.copy(spaces = c.spaces.map { it.copy(wallpaper = WallpaperSpec.Photo("used.jpg")) }) }
        WallpaperFiles.prune(tmp.root, c, now)
        assertTrue(used.exists()); assertFalse(old.exists()); assertTrue(fresh.exists())
    }

    @Test fun pruneKeepsAHomeSpacesPhotos() {
        val photo = tmp.newFile("mum.jpg").apply { setLastModified(0) }
        val c = Presets.initialConfig(setOf("family")).let { c -> c.copy(spaces = c.spaces.map { it.copy(photos = listOf("mum.jpg")) }) }
        WallpaperFiles.prune(tmp.root, c, 10_000_000L)
        assertTrue(photo.exists())
    }

}

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
class BundledPhotosTest {
    private val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test fun everyTimeOfDayPhotoLoads() {
        for (t in io.shah.spaceslauncher.ui.backdrop.TimeOfDay.entries) {
            val b = WallpaperFiles.load(context, t.photo, thumb = false)
            assertTrue(t.name, b != null && b.height > b.width)
        }
    }
}
