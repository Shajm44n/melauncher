package io.shah.spaceslauncher.ui.theme

import androidx.compose.runtime.CompositionLocalProvider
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

/** Work sits under Home's drawn sky, which follows the hour; no photos. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = S23)
class WorkSkyThemeTest {
    @get:Rule val compose = createComposeRule()

    private fun show(state: HomeUiState, loader: AskedPhotos = AskedPhotos(), now: Long = FIXED_NOW) = compose.setContent {
        CompositionLocalProvider(LocalIconLoader provides Sample.icons, LocalNow provides now, LocalPhotoLoader provides loader) {
            HomeHost(state, NoActions)
        }
    }

    @Test fun workAsksForNoPhotos() {
        val loader = AskedPhotos()
        show(Sample.state("work"), loader)
        compose.waitForIdle()
        assertEquals(emptyList<String>(), loader.asked)
    }

    /** Dark ink on paper would vanish on a night sky, so under the sky the words turn light. */
    @Test fun underTheSkyTheWordsTurnLight() {
        val work = Sample.state("work").space
        assertTrue(MonoTheme.tokensFor(work).dark)
        assertEquals(MonoTheme.tokens, MonoTheme.tokensFor(work.copy(drawnSky = false)))
        assertFalse(MonoTheme.tokensFor(work.copy(drawnSky = false)).dark)
    }

    private fun at(name: String, hour: Int) {
        show(Sample.state("work"), now = FIXED_NOW + (hour - 10) * 3_600_000L - 42 * 60_000L)
        compose.waitForIdle()
        compose.onNodeWithText("Work").assertIsDisplayed()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/work_$name.png")
    }
    @Test fun morning() = at("morning", 7)
    @Test fun afternoon() = at("afternoon", 14)
    @Test fun evening() = at("evening", 17)
    @Test fun dusk() = at("dusk", 19)
    @Test fun night() = at("night", 22)

    @Test fun withTheSkyOffWorkKeepsItsPaperLook() {
        val s = Sample.state("work")
        show(s.copy(space = s.space.copy(drawnSky = false)))
        compose.waitForIdle()
        compose.onNodeWithText("Work").assertIsDisplayed()
        assertEquals(ThemeId.MONO, s.space.theme)
    }
}
