package io.shah.spaceslauncher.ui.editor

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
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
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Needs Do Not Disturb access."))
        compose.onNodeWithText("Needs Do Not Disturb access.").assertExists()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/editor_focus.png")
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("More options"))
        compose.onNodeWithText("More options").performClick()
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Pause length"))
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/editor_more.png")
    }

    @Test fun editorSoundNeedsAccess() {
        val vm = SpaceEditorViewModel(store, "sleep")
        vm.setSoundMode(io.shah.spaceslauncher.model.SoundMode.SILENT)
        vm.setRingtone("content://tone/new")
        compose.setContent { FormTheme { SpaceEditorScreen(vm, apps, { null }, quietAccess = false, onAllowQuiet = {}, onPickPhoto = {}, onClose = {}, writeSettings = false) } }
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Ringtone"))
        compose.onNodeWithText("Needs Do Not Disturb access to change the ringer.").assertExists()
        compose.onNodeWithText("Not applied · allow “Modify system settings”").assertExists()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/editor_sound_access.png")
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
        compose.onNode(androidx.compose.ui.test.hasContentDescription("Spaces logo")).assertIsDisplayed()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/settings_about.png")
    }

    @Test fun launcherIconIsTheLogo() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val info = app.packageManager.getApplicationInfo(app.packageName, 0)
        assertEquals(io.shah.spaceslauncher.R.mipmap.ic_launcher, info.icon)
    }

    @Test fun editorRules() {
        val vm = SpaceEditorViewModel(store, "work")
        var askedNotifications = 0
        compose.setContent {
            FormTheme {
                SpaceEditorScreen(vm, apps, { null }, quietAccess = true, onAllowQuiet = {}, onPickPhoto = {}, onClose = {},
                    bluetoothDevices = { listOf("AA:BB:CC:DD:EE:FF" to "Car") }, onScheduleOn = { askedNotifications++ })
            }
        }
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Add a Wi-Fi network"))
        compose.onNodeWithText("Weekdays · 9:00–17:30").performClick()
        compose.waitForIdle()
        assertEquals(true, store.config.value!!.rules.first { it.id == "work-weekdays" }.enabled)
        assertEquals(1, askedNotifications)
        compose.onNodeWithText("Add a Bluetooth device").performClick()
        compose.onNodeWithText("Car").performClick()
        compose.waitForIdle()
        assertEquals(io.shah.spaceslauncher.model.Trigger.Bluetooth("AA:BB:CC:DD:EE:FF", "Car"), store.config.value!!.rules.first().trigger)
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Add a Wi-Fi network"))
        compose.onNodeWithText("When Car connects").assertExists()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/editor_rules.png")
        compose.onNodeWithText("Add a schedule").performClick()
        compose.onNodeWithText("Starts").assertExists()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/editor_schedule.png")
    }

    @Test fun settingsAutomaticSwitching() {
        val vm = SettingsViewModel(store, tmp.root)
        compose.setContent { FormTheme { SettingsScreen(vm, apps, { null }, quietAccess = true, onAllowQuiet = {}, onEditSpace = {}, onExport = {}, onImport = {}, onClose = {}) } }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("15 min"))
        compose.onNodeWithText("Sleep · Every day · 22:00–6:00").assertExists()
        compose.onNodeWithText("10 min").performClick()
        compose.waitForIdle()
        assertEquals(10, store.config.value!!.headsUpMinutes)
        compose.onAllNodes(androidx.compose.ui.test.hasContentDescription("Higher priority")).onFirst().performClick()
        compose.waitForIdle()
        assertEquals("work-weekdays", store.config.value!!.rules.first().id)
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/settings_rules.png")
    }

    @Test fun settingsRuleRowsToggleLowerAndShowSkips() {
        val vm = SettingsViewModel(store, tmp.root)
        compose.setContent { FormTheme { SettingsScreen(vm, apps, { null }, quietAccess = true, onAllowQuiet = {}, onEditSpace = {}, onExport = {}, onImport = {}, onClose = {}, ruleNote = { r -> if (r.id == store.config.value!!.rules.first().id) "Skipped today" else null }) } }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("15 min"))
        val first = store.config.value!!.rules.first()
        assertEquals(false, first.enabled)
        compose.onAllNodes(androidx.compose.ui.test.isToggleable()).onFirst().performClick()
        compose.waitForIdle()
        assertEquals(true, store.config.value!!.rules.first { it.id == first.id }.enabled)
        compose.onAllNodesWithText("Skipped today").onFirst().assertExists()
        compose.onAllNodes(androidx.compose.ui.test.hasContentDescription("Lower priority")).onFirst().performClick()
        compose.waitForIdle()
        assertEquals(first.id, store.config.value!!.rules[1].id)
    }

    @Test fun wifiRuleWithoutPreciseLocationSaysSo() {
        val vm = SpaceEditorViewModel(store, "work")
        vm.addWifi("Office")
        compose.setContent { FormTheme { SpaceEditorScreen(vm, apps, { null }, quietAccess = true, onAllowQuiet = {}, onPickPhoto = {}, onClose = {}, wifiAccess = false) } }
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Add a Wi-Fi network"))
        compose.onNodeWithText("On · needs precise location").assertExists()
    }

    // The fields alone: a dialog window holding a text field never goes idle under Robolectric.
    @Test fun wifiFieldsExplainPreciseAndPrefillOnceAllowed() {
        var access by androidx.compose.runtime.mutableStateOf(false)
        var ssid by androidx.compose.runtime.mutableStateOf("")
        compose.setContent { FormTheme { WifiFields(ssid, { ssid = it }, access, { if (access) "Home" else null }, {}) } }
        compose.onNodeWithText("Choose “Precise”, not “Approximate”, when Android asks.", substring = true).assertExists()
        access = true
        compose.waitForIdle()
        assertEquals("Home", ssid)
    }

    @Test fun doubleTapLockAsksWithDisclosureFirst() {
        val vm = SettingsViewModel(store, tmp.root)
        var opened = 0
        compose.setContent { FormTheme { SettingsScreen(vm, apps, { null }, quietAccess = true, onAllowQuiet = {}, onEditSpace = {}, onExport = {}, onImport = {}, onClose = {}, lockAccess = false, onAllowLock = { opened++ }) } }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Double-tap to lock"))
        compose.onNodeWithText("Double-tap to lock").performClick()
        compose.onNodeWithText("Not now").performClick()
        compose.waitForIdle()
        assertEquals(false, store.config.value!!.doubleTapLock)
        compose.onNodeWithText("Double-tap to lock").performClick()
        compose.onNodeWithText("only to lock the screen", substring = true).assertExists()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/settings_lock_disclosure.png")
        compose.onNodeWithText("Open Accessibility").performClick()
        compose.waitForIdle()
        assertEquals(true, store.config.value!!.doubleTapLock)
        assertEquals(1, opened)
        compose.onNodeWithText("Needs Accessibility access · turn on “Spaces: double-tap to lock”").assertExists()
    }

    @Test fun directInstallBuildHidesLockAndNotificationFeed() {
        val vm = SettingsViewModel(store, tmp.root)
        compose.setContent { FormTheme { SettingsScreen(vm, apps, { null }, quietAccess = true, onAllowQuiet = {}, onEditSpace = {}, onExport = {}, onImport = {}, onClose = {}, sensitiveServices = false) } }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Three-finger swipe changes Space"))
        compose.onNodeWithText("Double-tap to lock").assertDoesNotExist()
        compose.onNodeWithText("Show notifications and badges").assertDoesNotExist()
        compose.onNodeWithText("In the Play Store version", substring = true).assertExists()
    }

    @Test fun editorShowsWhatPausesWithoutMoreOptions() {
        val vm = io.shah.spaceslauncher.ui.editor.SpaceEditorViewModel(store, "work")
        compose.setContent {
            FormTheme {
                io.shah.spaceslauncher.ui.editor.SpaceEditorScreen(
                    vm, apps, { null }, quietAccess = true, onAllowQuiet = {}, onPickPhoto = {}, onClose = {},
                    pauseGroups = { setOf(Sample.insta.ref.pkg, Sample.youtube.ref.pkg) }, messengers = setOf(Sample.whatsapp.ref.pkg),
                )
            }
        }
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("PAUSE BEFORE OPENING"))
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Pause WhatsApp too"))
        compose.onNodeWithText("Instagram").assertExists()
        compose.onNodeWithText("Pause WhatsApp too").performClick()
        compose.waitForIdle()
        assertEquals(true, Sample.whatsapp.ref in store.config.value!!.spaces.first { it.id == "work" }.pauseApps)
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/editor_pause_list.png")
    }

    @Test fun homeEditorShowsItsPhotos() {
        kotlinx.coroutines.runBlocking { store.update { c -> c.copy(spaces = c.spaces.map { if (it.id == "family") it.copy(theme = io.shah.spaceslauncher.model.ThemeId.HEARTH, photos = listOf("a.jpg", "b.jpg")) else it }) } }
        val vm = io.shah.spaceslauncher.ui.editor.SpaceEditorViewModel(store, "family")
        var picks = 0
        compose.setContent {
            androidx.compose.runtime.CompositionLocalProvider(io.shah.spaceslauncher.ui.common.LocalPhotoLoader provides io.shah.spaceslauncher.ui.theme.FakePhotos) {
                FormTheme {
                    io.shah.spaceslauncher.ui.editor.SpaceEditorScreen(vm, apps, { null }, quietAccess = true, onAllowQuiet = {}, onPickPhoto = {}, onClose = {}, onPickPhotos = { picks++ })
                }
            }
        }
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Add photos"))
        compose.onNodeWithText("Add photos").performClick()
        assertEquals(1, picks)
        compose.onNodeWithContentDescription("Remove photo 2").performClick()
        compose.waitForIdle()
        assertEquals(listOf("a.jpg"), store.config.value!!.spaces.first { it.id == "family" }.photos)
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/editor_photos.png")
    }

    @Test fun settingsLeadsToEachHomesPhotos() {
        kotlinx.coroutines.runBlocking { store.update { c -> c.copy(spaces = c.spaces.map { if (it.id == "family") it.copy(theme = io.shah.spaceslauncher.model.ThemeId.HEARTH, photos = listOf("a.jpg", "b.jpg", "c.jpg")) else it }) } }
        var opened: String? = null
        val vm = SettingsViewModel(store, tmp.root)
        compose.setContent { FormTheme { SettingsScreen(vm, apps, { null }, quietAccess = true, onAllowQuiet = {}, onEditSpace = {}, onExport = {}, onImport = {}, onClose = {}, onEditPhotos = { opened = it }) } }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Photos for Home"))
        compose.onNodeWithText("3 photos").assertExists()
        compose.onNodeWithText("Photos for Home").performClick()
        assertEquals("family", opened)
    }

    @Test fun editorCanOpenAtThePhotos() {
        kotlinx.coroutines.runBlocking { store.update { c -> c.copy(spaces = c.spaces.map { if (it.id == "family") it.copy(theme = io.shah.spaceslauncher.model.ThemeId.HEARTH, photos = listOf("a.jpg")) else it }) } }
        val vm = io.shah.spaceslauncher.ui.editor.SpaceEditorViewModel(store, "family")
        compose.setContent {
            androidx.compose.runtime.CompositionLocalProvider(io.shah.spaceslauncher.ui.common.LocalPhotoLoader provides io.shah.spaceslauncher.ui.theme.FakePhotos) {
                FormTheme { io.shah.spaceslauncher.ui.editor.SpaceEditorScreen(vm, apps, { null }, quietAccess = true, onAllowQuiet = {}, onPickPhoto = {}, onClose = {}, startAtPhotos = true) }
            }
        }
        compose.onNodeWithText("Add photos").assertIsDisplayed()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/editor_photos_top.png")
    }

    /** Work's city photos for the time of day sit in its editor, under the look, and can be turned off. */
    @Test fun workEditorTurnsTheTimeOfDayPhotosOff() {
        kotlinx.coroutines.runBlocking { store.update { c -> c.copy(spaces = c.spaces.map { if (it.id == "work") it.copy(theme = ThemeId.MONO) else it }) } }
        val vm = io.shah.spaceslauncher.ui.editor.SpaceEditorViewModel(store, "work")
        compose.setContent { FormTheme { io.shah.spaceslauncher.ui.editor.SpaceEditorScreen(vm, apps, { null }, quietAccess = true, onAllowQuiet = {}, onPickPhoto = {}, onClose = {}) } }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Real photos for the time of day"))
        compose.onNodeWithText("Add photos").assertDoesNotExist()
        assertEquals(true, store.config.value!!.spaces.first { it.id == "work" }.timePhotos)
        compose.onNodeWithText("Real photos for the time of day").performClick()
        compose.waitForIdle()
        assertEquals(false, store.config.value!!.spaces.first { it.id == "work" }.timePhotos)
    }

    @Test fun movingBackgroundsCanBeTurnedOff() {
        val vm = SettingsViewModel(store, tmp.root)
        compose.setContent { FormTheme { SettingsScreen(vm, apps, { null }, quietAccess = true, onAllowQuiet = {}, onEditSpace = {}, onExport = {}, onImport = {}, onClose = {}) } }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Moving backgrounds"))
        assertEquals(true, store.config.value!!.liveBackgrounds)
        compose.onNodeWithText("Moving backgrounds").performClick()
        compose.waitForIdle()
        assertEquals(false, store.config.value!!.liveBackgrounds)
    }

    @Test fun logoPreview() {
        compose.setContent {
            androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(io.shah.spaceslauncher.R.drawable.ic_logo), "Spaces logo", Modifier.size(240.dp))
        }
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/logo.png")
    }
}
