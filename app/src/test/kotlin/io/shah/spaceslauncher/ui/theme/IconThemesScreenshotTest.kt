package io.shah.spaceslauncher.ui.theme

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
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
import io.shah.spaceslauncher.ui.theme.art.ArtTheme
import io.shah.spaceslauncher.ui.theme.mono.MonoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import androidx.compose.ui.test.performClick
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = S23)
class IconThemesScreenshotTest {
    @get:Rule val compose = createComposeRule()

    private fun show(state: HomeUiState) = compose.setContent {
        CompositionLocalProvider(LocalIconLoader provides Sample.icons, LocalNow provides FIXED_NOW) { HomeHost(state, NoActions) }
    }

    private fun check(name: String, state: HomeUiState, visibleText: String) {
        show(state)
        compose.onNodeWithText(visibleText).assertIsDisplayed()
        compose.waitForIdle()
        // Through the rule, so icons (loaded asynchronously) are in the picture.
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    @Test fun monoHome() = check("mono_home", Sample.state("work"), "Calendar")

    @Test fun monoPressed() {
        show(Sample.state("work"))
        compose.onNodeWithText("Calendar").performTouchInput { down(center) }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/mono_pressed.png")
    }

    @Test fun monoShowsPauseChip() = check("mono_work", Sample.state("work"), "Instagram, YouTube pause 3 s")

    @Test fun monoPauseChipOpensTheSpaceEditor() {
        var edited: String? = null
        val actions = object : io.shah.spaceslauncher.ui.HomeActions by NoActions { override fun onEditSpace(id: String) { edited = id } }
        compose.setContent {
            CompositionLocalProvider(LocalIconLoader provides Sample.icons, LocalNow provides FIXED_NOW) { HomeHost(Sample.state("work"), actions) }
        }
        compose.onNodeWithText("Instagram, YouTube pause 3 s").performClick()
        org.junit.Assert.assertEquals("work", edited)
    }

    @Test fun monoHidesPauseChipWhenNothingPauses() {
        show(Sample.state("work").copy(pauseApps = emptySet()))
        compose.onNodeWithText("pause 3 s", substring = true).assertDoesNotExist()
    }

    @Test fun artHome() = check("art_home", Sample.state("routine"), "ALARM")

    @Test fun artSheet() = check("art_sheet", Sample.state("routine").copy(drawerOpen = true), "Alarm") // Daily routine opens as a spiral; the centre app is named

    @Test fun themesAreRegistered() {
        assertEquals(MonoTheme, themeFor(ThemeId.MONO))
        assertEquals(ArtTheme, themeFor(ThemeId.ART))
    }
}
