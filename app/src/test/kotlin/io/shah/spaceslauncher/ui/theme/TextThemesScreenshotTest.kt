package io.shah.spaceslauncher.ui.theme

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import androidx.compose.ui.test.onNodeWithText
import io.shah.spaceslauncher.model.ThemeId
import io.shah.spaceslauncher.ui.FIXED_NOW
import io.shah.spaceslauncher.ui.HomeHost
import io.shah.spaceslauncher.ui.HomeUiState
import io.shah.spaceslauncher.ui.NoActions
import io.shah.spaceslauncher.ui.S23
import io.shah.spaceslauncher.ui.Sample
import io.shah.spaceslauncher.ui.common.LocalIconLoader
import io.shah.spaceslauncher.ui.common.LocalNow
import io.shah.spaceslauncher.ui.theme.black.BlackTheme
import io.shah.spaceslauncher.ui.theme.glass.GlassTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = S23)
class TextThemesScreenshotTest {
    @get:Rule val compose = createComposeRule()

    /** Through the rule, so icons (loaded asynchronously) are in the picture. */
    private fun capture(name: String) {
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    private fun check(name: String, state: HomeUiState, visibleText: String) {
        compose.setContent {
            CompositionLocalProvider(LocalIconLoader provides Sample.icons, LocalNow provides FIXED_NOW) { HomeHost(state, NoActions) }
        }
        compose.onNodeWithText(visibleText).assertIsDisplayed()
        capture(name)
    }

    @Test fun glassHome() = check("glass_home", Sample.state("family"), "Photos")

    @Test fun glassSearch() = check(
        "glass_search",
        Sample.state("family").copy(drawerOpen = true, query = "ca", results = listOf(Sample.calc, Sample.calendar, Sample.camera)),
        "Calculator",
    )

    @Test fun blackHome() = check("black_home", Sample.state("work", ThemeId.BLACK), "mail")

    @Test fun blackAllApps() = check("black_all_apps", Sample.state("work", ThemeId.BLACK).copy(drawerOpen = true), "Alarm") // Work opens as the A–Z list

    @Test fun blackSleepWarm() {
        check("black_sleep", Sample.state("sleep"), "Audiobook") // Sleep renders in Night now
        val sleep = Sample.state("sleep").space
        val work = Sample.state("work", ThemeId.BLACK).space
        assertEquals(ThemeId.NIGHT, sleep.theme) // Sleep has its own view now
        assertNotEquals(themeFor(ThemeId.BLACK).tokensFor(work).ink, themeFor(ThemeId.BLACK).tokensFor(sleep).ink)
    }

    @Test fun blackFocusShowsRing() {
        val state = Sample.state("focus").copy(focus = io.shah.spaceslauncher.ui.FocusState(50 * 60_000L, (24 * 60 + 12) * 1000L, FIXED_NOW + (24 * 60 + 12) * 1000L, "Work"))
        check("black_focus", state, "end focus early")
        compose.onNodeWithText("24:12").assertIsDisplayed()
    }

    @Test fun blackFocusDone() {
        val state = Sample.state("focus").copy(focus = io.shah.spaceslauncher.ui.FocusState(50 * 60_000L, 0, FIXED_NOW, "Work"))
        check("black_focus_done", state, "Focus done")
        compose.onNodeWithText("back to Work").assertIsDisplayed()
    }

    @Test fun glassShowsHiddenMailChip() = check("glass_family", Sample.state("family", ThemeId.GLASS), "Work mail hidden")

    @Test fun glassTilesShowPinned() {
        check("glass_tiles", Sample.state("family", ThemeId.GLASS), "Photos")
        compose.onNodeWithText("Video call").assertIsDisplayed()
    }

    @Test fun themesAreRegistered() {
        assertEquals(GlassTheme, themeFor(ThemeId.GLASS))
        assertEquals(BlackTheme, themeFor(ThemeId.BLACK))
    }
}
