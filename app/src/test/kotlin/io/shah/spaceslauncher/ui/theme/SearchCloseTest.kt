package io.shah.spaceslauncher.ui.theme

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.geometry.Offset
import io.shah.spaceslauncher.apps.InstalledApp
import io.shah.spaceslauncher.model.ThemeId
import io.shah.spaceslauncher.ui.FIXED_NOW
import io.shah.spaceslauncher.ui.HomeActions
import io.shah.spaceslauncher.ui.HomeHost
import io.shah.spaceslauncher.ui.NoActions
import io.shah.spaceslauncher.ui.S23
import io.shah.spaceslauncher.ui.Sample
import io.shah.spaceslauncher.ui.common.LocalIconLoader
import io.shah.spaceslauncher.ui.common.LocalNow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** With search open, a tap on empty space at the top closes it; a tap on an app still opens the app. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = S23)
class SearchCloseTest {
    @get:Rule val compose = createComposeRule()

    private class Recorder : HomeActions by NoActions {
        var closed = 0
        val opened = mutableListOf<String>()
        override fun onHome() { closed++ }
        override fun onAppTap(app: InstalledApp) { opened += app.label }
    }

    private fun open(theme: ThemeId): Recorder {
        val actions = Recorder()
        val state = Sample.state("work", theme).copy(drawerOpen = true, query = "ca", results = listOf(Sample.calc, Sample.camera))
        compose.setContent {
            CompositionLocalProvider(LocalIconLoader provides Sample.icons, LocalNow provides FIXED_NOW) { HomeHost(state, actions) }
        }
        return actions
    }

    private fun tapTopEdge() = compose.onRoot().performTouchInput { click(Offset(centerX, 3f * density)) }

    private fun check(theme: ThemeId) {
        val actions = open(theme)
        tapTopEdge()
        compose.waitForIdle()
        assertEquals("$theme: tap on empty top space closes search", 1, actions.closed)
        compose.onNodeWithText("Calculator", ignoreCase = true).performClick()
        assertEquals("$theme: tapping an app still opens it", listOf("Calculator"), actions.opened)
        assertEquals("$theme: tapping an app does not also close", 1, actions.closed)
    }

    @Test fun glass() = check(ThemeId.GLASS)
    @Test fun black() = check(ThemeId.BLACK)
    @Test fun mono() = check(ThemeId.MONO)
    @Test fun art() = check(ThemeId.ART)
}
