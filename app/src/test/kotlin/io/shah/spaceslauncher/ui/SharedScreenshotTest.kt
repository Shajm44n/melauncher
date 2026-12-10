package io.shah.spaceslauncher.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.doubleClick
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.github.takahirom.roborazzi.captureRoboImage
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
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

    /** Through the rule, so icons (loaded asynchronously) are in the picture. */
    private fun capture(name: String) {
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    private fun show(state: HomeUiState, actions: HomeActions = NoActions) = compose.setContent {
        CompositionLocalProvider(LocalIconLoader provides Sample.icons, LocalNow provides FIXED_NOW) {
            HomeHost(state, actions)
        }
    }

    @Test fun hostShowsSpaceNameAndDock() {
        show(Sample.state("work"))
        compose.onNodeWithText("Work", substring = true).assertIsDisplayed()
        capture("shared_host_work")
    }

    @Test fun pauseOverlayShowsCountdown() {
        val s = Sample.state("sleep").copy(pause = PauseState(Sample.insta, 3))
        show(s)
        compose.onNodeWithText("Opening Instagram").assertIsDisplayed()
        compose.onNodeWithText("3").assertIsDisplayed()
        capture("shared_pause")
    }

    @Test fun pickerListsSpaces() {
        val s = Sample.state("work").copy(pickerOpen = true)
        show(s)
        compose.onNodeWithText("Daily routine").assertIsDisplayed()
        capture("shared_picker")
    }

    @Test fun pickerMentionsSuggestions() {
        show(Sample.state("work").copy(pickerOpen = true, suggestionCount = 2))
        compose.onNodeWithText("2 suggestions for your Spaces").assertIsDisplayed()
        capture("shared_picker_tips")
    }

    @Test fun pickerQuietWithoutSuggestions() {
        show(Sample.state("work").copy(pickerOpen = true))
        assertEquals(0, compose.onAllNodesWithText("suggestion", substring = true).fetchSemanticsNodes().size)
    }

    @Test fun heldCardShowsApps() {
        show(Sample.state("routine").copy(held = HeldSummary("Focus", 80, listOf("WhatsApp" to 7, "Gmail" to 3))))
        compose.onNodeWithText("WhatsApp 7 · Gmail 3", substring = true).assertIsDisplayed()
        capture("shared_held_apps")
    }

    @Test fun switchBannerWithUndo() {
        var undone = false
        show(Sample.state("work").copy(banner = "Switched to Work · weekday schedule"), object : HomeActions by NoActions { override fun onUndoSwitch() { undone = true } })
        compose.onNodeWithText("Switched to Work · weekday schedule").assertIsDisplayed()
        capture("banner")
        compose.onNodeWithText("Undo").performClick()
        assertTrue(undone)
    }

    @Test fun bannerPushesHomeDown() {
        show(Sample.state("work").copy(banner = "Switched to Work · weekday schedule"))
        val banner = compose.onNodeWithText("Switched to Work · weekday schedule").fetchSemanticsNode().boundsInRoot
        val top = compose.onAllNodesWithText("Work").fetchSemanticsNodes().minOf { it.boundsInRoot.top }
        assertTrue("Space name at $top starts above the banner's bottom ${banner.bottom}", top >= banner.bottom)
    }

    @Test fun doubleTapOnEmptyHomeLocksButAppsStillOpen() {
        var locks = 0; var opened = 0
        val actions = object : HomeActions by NoActions {
            override fun onDoubleTapHome() { locks++ }
            override fun onAppTap(app: io.shah.spaceslauncher.apps.InstalledApp) { opened++ }
        }
        var on by androidx.compose.runtime.mutableStateOf(false)
        compose.setContent {
            CompositionLocalProvider(LocalIconLoader provides Sample.icons, LocalNow provides FIXED_NOW) {
                HomeHost(Sample.state("work").copy(doubleTapLock = on), actions)
            }
        }
        val middle = androidx.compose.ui.geometry.Offset(compose.onRoot().fetchSemanticsNode().size.width / 2f, compose.onRoot().fetchSemanticsNode().size.height * 0.45f)
        compose.onRoot().performTouchInput { doubleClick(middle) }
        compose.waitForIdle()
        assertEquals(0, locks)
        on = true
        compose.waitForIdle()
        compose.onRoot().performTouchInput { doubleClick(middle) }
        compose.waitForIdle()
        assertEquals(1, locks)
        compose.onAllNodesWithText("Mail").onFirst().performClick()
        compose.waitForIdle()
        assertEquals(1, opened)
    }

    @Test fun doubleTapLocksOnEveryTheme() {
        var locks = 0
        val actions = object : HomeActions by NoActions { override fun onDoubleTapHome() { locks++ } }
        val ids = listOf("work", "family", "routine", "focus", "sleep")
        var id by androidx.compose.runtime.mutableStateOf(ids.first())
        compose.setContent {
            CompositionLocalProvider(LocalIconLoader provides Sample.icons, LocalNow provides FIXED_NOW) {
                HomeHost(Sample.state(id).copy(doubleTapLock = true), actions)
            }
        }
        ids.forEachIndexed { i, s ->
            id = s
            compose.waitForIdle()
            val size = compose.onRoot().fetchSemanticsNode().size
            compose.onRoot().performTouchInput { doubleClick(androidx.compose.ui.geometry.Offset(size.width * 0.9f, size.height * 0.62f)) }
            compose.waitForIdle()
            assertEquals("double-tap in $s", i + 1, locks)
        }
    }

    @Test fun monoFeed() {
        show(Sample.state("work").copy(notes = listOf(io.shah.spaceslauncher.notify.Note("k", "com.slack", "Ana: lunch at 1?", "In #team", FIXED_NOW - 4 * 60_000)), badges = mapOf("pkg.mail" to 3)))
        compose.onNodeWithText("Ana: lunch at 1?").assertIsDisplayed()
        capture("mono_feed")
    }

    @Test fun glassFeed() {
        show(Sample.state("family").copy(notes = listOf(io.shah.spaceslauncher.notify.Note("k", "com.whatsapp", "Mum", "Dinner at 8", FIXED_NOW - 60_000))))
        compose.onNodeWithText("Dinner at 8").assertIsDisplayed()
        capture("glass_feed")
    }

    @Test fun heldCardShowsTime() {
        val s = Sample.state("routine").copy(held = HeldSummary("Focus", 80))
        show(s)
        compose.onNodeWithText("You were in Focus for 1 h 20 min", substring = true).assertIsDisplayed()
    }

    @Test fun pickerScrollsWithManySpaces() {
        val base = Sample.state("work")
        val many = (1..12).map { base.space.copy(id = "s$it", name = "Space $it") }
        show(base.copy(spaces = many, pickerOpen = true))
        compose.onNodeWithText("Settings").performScrollTo().assertIsDisplayed()
    }

    @Test fun pickerEditsAnySpaceAndMarksTheCurrentOne() {
        var edited: String? = null
        val actions = object : HomeActions by NoActions { override fun onEditSpace(id: String) { edited = id } }
        compose.setContent {
            androidx.compose.runtime.CompositionLocalProvider(io.shah.spaceslauncher.ui.common.LocalIconLoader provides Sample.icons, io.shah.spaceslauncher.ui.common.LocalNow provides FIXED_NOW) {
                HomeHost(Sample.state("work").copy(pickerOpen = true), actions)
            }
        }
        assertEquals(1, compose.onAllNodesWithText("Now").fetchSemanticsNodes().size)
        compose.onNodeWithContentDescription("Edit Daily routine").performClick()
        assertEquals("routine", edited)
    }
}
