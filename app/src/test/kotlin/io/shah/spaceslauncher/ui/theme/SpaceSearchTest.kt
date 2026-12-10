package io.shah.spaceslauncher.ui.theme

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import io.shah.spaceslauncher.model.SearchBar
import io.shah.spaceslauncher.model.SearchStyle
import io.shah.spaceslauncher.model.ThemeId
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
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Each Space's search bar: where it sits, its words, and its web search, in every theme. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = S23)
class SpaceSearchTest(private val theme: ThemeId) {
    companion object {
        @JvmStatic @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun themes() = ThemeId.entries.map { arrayOf<Any>(it) }
    }

    @get:Rule val compose = createComposeRule()

    private class Recorder : HomeActions by NoActions {
        var drawerOpened = 0
        val webSearches = mutableListOf<String>()
        override fun onOpenDrawer() { drawerOpened++ }
        override fun onWebSearch(query: String) { webSearches += query }
    }

    private fun show(search: SearchStyle, edit: (HomeUiState) -> HomeUiState = { it }): Recorder {
        val actions = Recorder()
        val base = Sample.state("work", theme)
        val state = edit(base.copy(space = base.space.copy(search = search)))
        compose.setContent {
            CompositionLocalProvider(LocalIconLoader provides Sample.icons, LocalNow provides FIXED_NOW) { HomeHost(state, actions) }
        }
        return actions
    }

    private fun barTop(hint: String) = compose.onNodeWithText(hint).getUnclippedBoundsInRoot().top

    @Test fun barAtTopSitsInTheUpperHalfAndOpensSearch() {
        val actions = show( SearchStyle(SearchBar.TOP, "Find it"))
        assertTrue("$theme: top bar", barTop("Find it") < 442.dp)
        compose.onNodeWithText("Find it").performClick()
        assertEquals("$theme", 1, actions.drawerOpened)
    }

    @Test fun barAtBottomSitsInTheLowerHalf() {
        show( SearchStyle(SearchBar.BOTTOM, "Find it"))
        assertTrue("$theme: bottom bar", barTop("Find it") > 442.dp)
    }

    @Test fun hiddenBarShowsNoBar() {
        show( SearchStyle(SearchBar.HIDDEN, "Find it"))
        assertEquals("$theme", 0, compose.onAllNodesWithTextCount("Find it"))
    }

    @Test fun openSearchShowsTheSpacesWords() {
        show( SearchStyle(SearchBar.HIDDEN, "Find it")) { it.copy(drawerOpen = true) }
        compose.onNodeWithText("Find it").assertIsDisplayed()
    }

    @Test fun webSearchOfferedWhenOn() {
        val actions = show( SearchStyle(web = true)) { it.copy(drawerOpen = true, query = "weather", results = emptyList()) }
        compose.onNodeWithText("Search the web for “weather”").performClick()
        assertEquals("$theme", listOf("weather"), actions.webSearches)
    }

    @Test fun noWebSearchWhenOff() {
        show( SearchStyle(web = false)) { it.copy(drawerOpen = true, query = "weather", results = emptyList()) }
        assertEquals("$theme", 0, compose.onAllNodesWithTextCount("Search the web for “weather”"))
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesWithTextCount(text: String) =
        onAllNodes(androidx.compose.ui.test.hasText(text), useUnmergedTree = true).fetchSemanticsNodes().size
}
