package io.shah.spaceslauncher.ui.theme

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import io.shah.spaceslauncher.model.ThemeId
import io.shah.spaceslauncher.ui.FIXED_NOW
import io.shah.spaceslauncher.ui.HomeHost
import io.shah.spaceslauncher.ui.HomeUiState
import io.shah.spaceslauncher.ui.NoActions
import io.shah.spaceslauncher.ui.S23
import io.shah.spaceslauncher.ui.Sample
import io.shah.spaceslauncher.ui.common.LocalIconLoader
import io.shah.spaceslauncher.ui.common.LocalNow
import io.shah.spaceslauncher.ui.common.LocalPhotoLoader
import io.shah.spaceslauncher.ui.common.PhotoLoader
import io.shah.spaceslauncher.ui.theme.mono.MonoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Work's home sits on a real photo for the time of day: sunrise, a sunny meadow, golden evening, dusk, a moonlit night. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = S23)
class WorkPhotosThemeTest {
    @get:Rule val compose = createComposeRule()

    private fun showWith(loader: PhotoLoader, state: HomeUiState, now: Long = FIXED_NOW) = compose.setContent {
        CompositionLocalProvider(LocalIconLoader provides Sample.icons, LocalNow provides now, LocalPhotoLoader provides loader) {
            HomeHost(state, NoActions)
        }
    }

    @Test fun workShowsThePhotoForNow() {
        val loader = AskedPhotos()
        showWith(loader, Sample.state("work"))
        compose.waitForIdle()
        assertEquals(listOf("asset:hearth/morning.jpg"), loader.asked.distinct())
    }

    @Test fun turnedOffWorkKeepsItsPaperLook() {
        val loader = AskedPhotos()
        val s = Sample.state("work")
        showWith(loader, s.copy(space = s.space.copy(timePhotos = false)))
        compose.waitForIdle()
        assertEquals(emptyList<String>(), loader.asked)
    }

    /** Dark ink on paper would vanish on a night skyline, so over photos the words turn light. */
    @Test fun overPhotosTheWordsTurnLight() {
        val work = Sample.state("work").space
        assertTrue(MonoTheme.tokensFor(work).dark)
        assertFalse(MonoTheme.tokensFor(work.copy(timePhotos = false)).dark)
        assertEquals(MonoTheme.tokens, MonoTheme.tokensFor(work.copy(theme = ThemeId.MONO, timePhotos = false)))
    }

    /** The real bundled photos, one screenshot per part of the day. */
    private fun real(name: String, hour: Int) {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val loader = PhotoLoader { n, thumb -> io.shah.spaceslauncher.effects.WallpaperFiles.load(context, n, thumb)?.asImageBitmap() }
        showWith(loader, Sample.state("work"), FIXED_NOW + (hour - 10) * 3_600_000L - 42 * 60_000L)
        compose.waitForIdle()
        compose.onNodeWithText("Work").assertIsDisplayed()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/work_$name.png")
    }
    @Test fun realMorning() = real("morning", 7)
    @Test fun realAfternoon() = real("afternoon", 14)
    @Test fun realEvening() = real("evening", 17)
    @Test fun realDusk() = real("dusk", 19)
    @Test fun realNight() = real("night", 22)
}
