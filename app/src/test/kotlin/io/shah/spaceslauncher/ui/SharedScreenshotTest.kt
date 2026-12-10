package io.shah.spaceslauncher.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.runtime.CompositionLocalProvider
import io.shah.spaceslauncher.ui.common.LocalIconLoader
import io.shah.spaceslauncher.ui.common.LocalNow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = S23)
class SharedScreenshotTest {
    @get:Rule val compose = createComposeRule()

    private fun show(state: HomeUiState) = compose.setContent {
        CompositionLocalProvider(LocalIconLoader provides Sample.icons, LocalNow provides FIXED_NOW) {
            HomeHost(state, NoActions)
        }
    }

    @Test fun hostShowsSpaceNameAndDock() {
        show(Sample.state("work"))
        compose.onNodeWithText("Work", substring = true).assertIsDisplayed()
        snap("shared_host_work") { HomeHost(Sample.state("work"), NoActions) }
    }

    @Test fun pauseOverlayShowsCountdown() {
        val s = Sample.state("sleep").copy(pause = PauseState(Sample.insta, 3))
        show(s)
        compose.onNodeWithText("Opening Instagram").assertIsDisplayed()
        compose.onNodeWithText("3").assertIsDisplayed()
        snap("shared_pause") { HomeHost(s, NoActions) }
    }

    @Test fun pickerListsSpaces() {
        val s = Sample.state("work").copy(pickerOpen = true)
        show(s)
        compose.onNodeWithText("Daily routine").assertIsDisplayed()
        snap("shared_picker") { HomeHost(s, NoActions) }
    }

    @Test fun heldCardShowsTime() {
        val s = Sample.state("routine").copy(held = HeldSummary("Focus", 80))
        show(s)
        compose.onNodeWithText("You were in Focus for 1 h 20 min", substring = true).assertIsDisplayed()
    }
}
