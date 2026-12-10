package io.shah.spaceslauncher.ui.theme

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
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
import io.shah.spaceslauncher.ui.common.timeText
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = S23)
class NightThemeTest {
    @get:Rule val compose = createComposeRule()

    private fun show(state: HomeUiState) = compose.setContent {
        CompositionLocalProvider(LocalIconLoader provides Sample.icons, LocalNow provides FIXED_NOW) { HomeHost(state, NoActions) }
    }

    private val sleep = Sample.state("sleep")

    @Test fun sleepUsesNight() = assertEquals(ThemeId.NIGHT, sleep.space.theme)

    @Test fun alarmLineShowsTimeAndSleepLeft() {
        val alarm = FIXED_NOW + (7 * 60 + 57) * 60_000L
        show(sleep.copy(nextAlarmMs = alarm))
        compose.onNodeWithText("Alarm ${timeText(alarm)} · 7 h 57 min of sleep").assertIsDisplayed()
        compose.onNodeWithText("Quiet until morning. Calls from starred contacts still ring.").assertIsDisplayed()
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/night_sleep.png")
    }

    @Test fun noAlarmNoLine() {
        show(sleep)
        assertEquals(0, compose.onAllNodesWithText("of sleep", substring = true).fetchSemanticsNodes().size)
    }

    @Test fun tilesShowPinnedApps() {
        show(sleep)
        compose.onNodeWithText("Audiobook").assertIsDisplayed()
        compose.onNodeWithText("Phone").assertIsDisplayed()
    }
}
