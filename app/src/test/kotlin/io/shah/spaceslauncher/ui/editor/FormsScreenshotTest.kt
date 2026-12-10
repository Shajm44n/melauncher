package io.shah.spaceslauncher.ui.editor

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.onFirst
import com.github.takahirom.roborazzi.captureRoboImage
import io.shah.spaceslauncher.model.Presets
import io.shah.spaceslauncher.model.ThemeId
import io.shah.spaceslauncher.ui.FakeConfigRepository
import io.shah.spaceslauncher.ui.S23
import io.shah.spaceslauncher.ui.Sample
import io.shah.spaceslauncher.ui.common.FormTheme
import io.shah.spaceslauncher.ui.settings.SettingsScreen
import io.shah.spaceslauncher.ui.settings.SettingsViewModel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = S23)
class FormsScreenshotTest {
    @get:Rule val compose = createComposeRule()
    @get:Rule val tmp = TemporaryFolder()
    private val store = FakeConfigRepository(Presets.initialConfig(Presets.builtIn().map { it.id }.toSet(), ThemeId.GLASS).copy(firstRunDone = true))
    private val apps = Sample.state("work").allApps

    @Test fun editorFocusWithoutDndAccess() {
        val vm = SpaceEditorViewModel(store, "focus")
        compose.setContent { FormTheme { SpaceEditorScreen(vm, apps, { null }, quietAccess = false, onAllowQuiet = {}, onPickPhoto = {}, onClose = {}) } }
        compose.onNodeWithText("Needs Do Not Disturb access.").assertExists()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/editor_focus.png")
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("More options"))
        compose.onNodeWithText("More options").performClick()
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Pause length"))
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/editor_more.png")
    }

    @Test fun editorSearchSection() {
        val vm = SpaceEditorViewModel(store, "work")
        compose.setContent { FormTheme { SpaceEditorScreen(vm, apps, { null }, quietAccess = true, onAllowQuiet = {}, onPickPhoto = {}, onClose = {}) } }
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Offer web search"))
        compose.onNodeWithText("Swipe up only").performClick()
        compose.waitForIdle()
        assertEquals(io.shah.spaceslauncher.model.SearchBar.HIDDEN, store.config.value!!.spaces.first { it.id == "work" }.search.bar)
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/editor_search.png")
    }

    @Test fun settings() {
        val vm = SettingsViewModel(store, tmp.root)
        compose.setContent { FormTheme { SettingsScreen(vm, apps, { null }, quietAccess = false, onAllowQuiet = {}, onEditSpace = {}, onExport = {}, onImport = {}, onClose = {}) } }
        compose.onNodeWithText("Add a Space").assertExists()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/settings.png")
    }

    private val tip = io.shah.spaceslauncher.model.Suggestion(
        io.shah.spaceslauncher.model.TipKind.PIN, "work", io.shah.spaceslauncher.model.AppRef("com.slack", "a"),
        "Pin Slack to Work", "Opened 12 times here this week", 12,
    )

    private fun showTips(tips: io.shah.spaceslauncher.learn.Tips): SettingsViewModel {
        val vm = SettingsViewModel(store, tmp.root, suggestions = io.shah.spaceslauncher.learn.Suggestions { tips })
        vm.refreshTips()
        compose.setContent { FormTheme { SettingsScreen(vm, apps, { null }, quietAccess = true, onAllowQuiet = {}, onEditSpace = {}, onExport = {}, onImport = {}, onClose = {}, onAllowUsage = { askedUsage = true }) } }
        return vm
    }
    private var askedUsage = false

    @Test fun settingsShowsSuggestions() {
        showTips(io.shah.spaceslauncher.learn.Tips(true, listOf(tip)))
        compose.onNodeWithText("Pin Slack to Work").assertIsDisplayed()
        compose.onNodeWithText("Opened 12 times here this week").assertIsDisplayed()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/settings_suggestions.png")
        compose.onNodeWithText("Apply").performClick()
        compose.waitForIdle()
        assertEquals(io.shah.spaceslauncher.model.Slot.Fixed(tip.app), store.config.value!!.spaces.first { it.id == "work" }.pinned.last())
    }

    @Test fun settingsAsksForUsageAccessWhenMissing() {
        showTips(io.shah.spaceslauncher.learn.Tips(false, emptyList()))
        compose.onNodeWithText("Allow usage access").performClick()
        assertEquals(true, askedUsage)
    }

    @Test fun settingsGalleryOffersOptionalSpaces() {
        val vm = SettingsViewModel(store, tmp.root)
        compose.setContent { FormTheme { SettingsScreen(vm, apps, { null }, quietAccess = true, onAllowQuiet = {}, onEditSpace = {}, onExport = {}, onImport = {}, onClose = {}) } }
        compose.onNodeWithText("Add a Space").performClick()
        compose.onNodeWithText("Drive").assertIsDisplayed()
        compose.onNodeWithText("Blank Space").assertIsDisplayed()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/settings_gallery.png")
        compose.onNodeWithText("Detox").performClick()
        compose.waitForIdle()
        assertEquals("detox", store.config.value!!.spaces.last().id)
    }

    @Test fun settingsAboutNamesDeveloper() {
        val vm = SettingsViewModel(store, tmp.root)
        compose.setContent { FormTheme { SettingsScreen(vm, apps, { null }, quietAccess = false, onAllowQuiet = {}, onEditSpace = {}, onExport = {}, onImport = {}, onClose = {}) } }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Shajmaan Sharafudheen"))
        compose.onNodeWithText("Shajmaan Sharafudheen").assertIsDisplayed()
        compose.onNodeWithText("Developer").assertIsDisplayed()
    }
}
