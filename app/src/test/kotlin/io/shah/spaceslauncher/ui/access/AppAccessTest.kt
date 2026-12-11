package io.shah.spaceslauncher.ui.access

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.github.takahirom.roborazzi.captureRoboImage
import io.shah.spaceslauncher.apps.InstalledApp
import io.shah.spaceslauncher.model.AppAccess
import io.shah.spaceslauncher.ui.FIXED_NOW
import io.shah.spaceslauncher.ui.HomeActions
import io.shah.spaceslauncher.ui.HomeHost
import io.shah.spaceslauncher.ui.HomeUiState
import io.shah.spaceslauncher.ui.NoActions
import io.shah.spaceslauncher.ui.S23
import io.shah.spaceslauncher.ui.Sample
import io.shah.spaceslauncher.ui.common.LocalIconLoader
import io.shah.spaceslauncher.ui.common.LocalNow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = S23)
class AppAccessTest {
    @get:Rule val compose = createComposeRule()
    private val opened = mutableListOf<InstalledApp>()
    private val actions = object : HomeActions by NoActions { override fun onAppTap(app: InstalledApp) { opened += app } }

    private fun open(spaceId: String, access: AppAccess, tweak: (HomeUiState) -> HomeUiState = { it }) {
        val s = Sample.state(spaceId).let { it.copy(space = it.space.copy(appAccess = access), drawerOpen = true) }.let(tweak)
        compose.setContent {
            CompositionLocalProvider(LocalIconLoader provides Sample.icons, LocalNow provides FIXED_NOW) { HomeHost(s, actions) }
        }
    }

    private fun shot(name: String) { compose.waitForIdle(); compose.onRoot().captureRoboImage("build/outputs/roborazzi/access_$name.png") }

    private val many = (0 until 300).map { Sample.app("App %03d".format(it)) }
    private val alphabet = ('A'..'Z').map { Sample.app("$it-app") }

    @Test fun listRailJumps() {
        open("work", AppAccess.LIST) { it.copy(allApps = alphabet) }
        shot("list")
        compose.onNodeWithTag("rail-Z").performClick()
        compose.onNodeWithText("Z-app").assertIsDisplayed().performClick()
        assertEquals("Z-app", opened.single().label)
    }

    @Test fun drawerShowsIconsOverHome() {
        open("family", AppAccess.DRAWER)
        shot("drawer")
        compose.onNodeWithText("Gmail").performClick()
        assertEquals(Sample.gmail, opened.single())
    }

    @Test fun glassFloatsFrostedCardsOverBlurredHome() {
        var closed = 0
        val s = Sample.state("family").let { it.copy(space = it.space.copy(appAccess = AppAccess.GLASS), drawerOpen = true) }
        val acts = object : HomeActions by NoActions {
            override fun onAppTap(app: InstalledApp) { opened += app }
            override fun onHome() { closed++ }
        }
        compose.setContent { CompositionLocalProvider(LocalIconLoader provides Sample.icons, LocalNow provides FIXED_NOW) { HomeHost(s, acts) } }
        compose.onNodeWithTag("glass-backdrop").assertExists() // home stays underneath, blurred
        compose.onNodeWithTag("glass").assertExists()
        shot("glass")
        compose.onNodeWithText("Gmail").performClick()
        assertEquals(Sample.gmail, opened.single())
        compose.onNodeWithTag("glass-close").performClick()
        assertEquals(1, closed)
    }

    @Test fun spiralWithManyApps() {
        open("routine", AppAccess.SPIRAL) { it.copy(allApps = many) }
        val shown = compose.onAllNodes(hasContentDescription("App ", substring = true)).fetchSemanticsNodes().size
        assertTrue("only a turn or so is composed, got $shown", shown in 1..40)
        compose.onNodeWithContentDescription("Alarm").performClick() // a home app, at the centre
        assertEquals(Sample.alarm, opened.single())
        compose.onNodeWithTag("spiral").performTouchInput { swipeUp() }
        compose.waitForIdle()
        assertTrue(compose.onAllNodes(hasContentDescription("App 03", substring = true)).fetchSemanticsNodes().isNotEmpty())
    }

    @Test fun spiralOfTheSpacesApps() {
        open("routine", AppAccess.SPIRAL)
        shot("spiral")
        compose.onNodeWithContentDescription("Fitness").performClick()
        assertEquals(Sample.fitness, opened.single())
    }

    @Test fun spiralPointsMoveOutwards() {
        val radii = (0..SPIRAL_VISIBLE).map { spiralPoint(it.toFloat(), 0f).getDistance() }
        assertEquals(0f, radii[0])
        assertTrue(radii.zipWithNext().all { (a, b) -> b > a })
        assertTrue("fits a 412 dp wide screen", radii.last() < 190f)
    }

    @Test fun searchOnlyShowsNothingUntilTyped() {
        open("focus", AppAccess.SEARCH) { it.copy(allApps = Sample.all) }
        shot("search")
        assertEquals(0, compose.onAllNodesWithText("Gmail").fetchSemanticsNodes().size)
        compose.onNode(hasSetTextAction()).assertExists()
    }

    @Test fun searchOnlyShowsResults() {
        open("focus", AppAccess.SEARCH) { it.copy(query = "gm", results = listOf(Sample.gmail)) }
        compose.onNodeWithText("Gmail").performClick()
        assertEquals(Sample.gmail, opened.single())
    }

    @Test fun wheelOpensTheAppTapped() {
        open("sleep", AppAccess.WHEEL)
        shot("wheel")
        compose.onNodeWithText(Sample.all.first().label).performClick()
        assertEquals(Sample.all.first(), opened.single())
    }

    @Test fun wheelWithManyApps() {
        open("sleep", AppAccess.WHEEL) { it.copy(allApps = many) }
        compose.onNodeWithTag("wheel").performTouchInput { swipeUp() }
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("App 000").fetchSemanticsNodes().isEmpty())
    }

    @Test fun tilesShowBigNames() {
        open("work", AppAccess.TILES)
        shot("tiles")
        compose.onNodeWithText("Maps").performClick()
        assertEquals(Sample.maps, opened.single())
    }

    @Test fun queryShowsResultsInsteadOfTheStyle() {
        open("routine", AppAccess.SPIRAL) { it.copy(query = "chr", results = listOf(Sample.chrome)) }
        compose.onNodeWithText("Chrome").performClick()
        assertEquals(Sample.chrome, opened.single())
    }

    @Test fun emptyListsDontCrash() {
        AppAccess.entries.forEach { a -> assertTrue(a.label.isNotBlank()) }
        open("work", AppAccess.SPIRAL) { it.copy(allApps = emptyList(), pinned = emptyList()) }
        compose.onNodeWithText("No apps here", substring = true).assertExists()
    }

    private val recents get() = listOf(Sample.gmail) + (1..5).map { Sample.app("Recent$it") }

    @Test fun listShowsRecentStripAboveAZ() {
        open("work", AppAccess.LIST) { it.copy(allApps = alphabet + recents, recent = recents) }
        compose.onNodeWithTag("recent-strip").assertIsDisplayed()
        compose.onNodeWithTag("recent-${Sample.gmail.ref}").performClick()
        assertEquals(Sample.gmail, opened.single())
    }

    @Test fun drawerShowsRecentStripAndLetterHeaders() {
        open("family", AppAccess.DRAWER) { it.copy(allApps = alphabet + recents, recent = recents) }
        shot("drawer_recent")
        compose.onNodeWithTag("recent-strip", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("letter-A", useUnmergedTree = true).assertExists()
    }

    @Test fun glassShowsRecentStrip() {
        open("family", AppAccess.GLASS) { it.copy(allApps = alphabet + recents, recent = recents) }
        compose.onNodeWithTag("recent-strip").assertIsDisplayed()
    }

    @Test fun recentStripHiddenWhileTypingOrEmpty() {
        open("work", AppAccess.LIST) { it.copy(allApps = alphabet) }
        compose.onNodeWithTag("recent-strip").assertDoesNotExist()
    }

    @Test fun recentStripHiddenWhenQueryNotBlank() {
        open("work", AppAccess.LIST) { it.copy(allApps = alphabet + recents, recent = recents, query = "a", results = alphabet) }
        compose.onNodeWithTag("recent-strip").assertDoesNotExist()
    }

    @Test fun searchKeySubmits() {
        var submitted = 0
        val a = object : HomeActions by NoActions { override fun onSubmitSearch() { submitted++ } }
        val s = Sample.state("work").let { it.copy(space = it.space.copy(appAccess = AppAccess.LIST), drawerOpen = true) }
        compose.setContent { CompositionLocalProvider(LocalIconLoader provides Sample.icons, LocalNow provides FIXED_NOW) { HomeHost(s, a) } }
        compose.onNode(hasSetTextAction()).performImeAction()
        assertEquals(1, submitted)
    }
}
