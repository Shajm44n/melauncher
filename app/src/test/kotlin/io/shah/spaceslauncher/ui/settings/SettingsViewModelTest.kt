package io.shah.spaceslauncher.ui.settings

import io.shah.spaceslauncher.model.Presets
import io.shah.spaceslauncher.model.Role
import io.shah.spaceslauncher.model.Slot
import io.shah.spaceslauncher.model.ThemeId
import io.shah.spaceslauncher.ui.FakeConfigRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    @get:Rule val tmp = TemporaryFolder()
    private val start = Presets.initialConfig(setOf("work", "family"), ThemeId.GLASS)
    private val store = FakeConfigRepository(start)
    private val c get() = store.config.value!!
    private var changes = 0
    private fun vm(io: kotlinx.coroutines.CoroutineDispatcher = UnconfinedTestDispatcher()) =
        SettingsViewModel(store, tmp.root, io = io, onChanged = { changes++ })

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    private val slack = io.shah.spaceslauncher.model.AppRef("com.slack", "a")
    private val pinTip = io.shah.spaceslauncher.model.Suggestion(io.shah.spaceslauncher.model.TipKind.PIN, "work", slack, "Pin Slack to Work", "Opened 8 times here this week", 8)
    private val tips = io.shah.spaceslauncher.learn.Suggestions { io.shah.spaceslauncher.learn.Tips(true, listOf(pinTip)) }
    private fun tipVm() = SettingsViewModel(store, tmp.root, io = UnconfinedTestDispatcher(), suggestions = tips).also { it.refreshTips() }

    @Test fun applyTipChangesSpaceAndDropsTip() {
        val vm = tipVm()
        vm.applyTip(pinTip)
        assertEquals(Slot.Fixed(slack), c.spaces.first { it.id == "work" }.pinned.last())
        assertEquals(emptyList<Any>(), tips.state.value!!.list)
    }

    @Test fun dismissTipRemembersIt() {
        val vm = tipVm()
        vm.dismissTip(pinTip)
        assertEquals(setOf(pinTip.id), c.dismissedTips)
        assertEquals(emptyList<Any>(), tips.state.value!!.list)
        assertEquals(c.spaces, start.spaces)
    }

    @Test fun notesOnHomeToggles() {
        val vm = vm()
        vm.setNotesOnHome(true)
        assertEquals(true, c.notesOnHome)
    }

    @Test fun galleryAddsOnce() {
        val vm = vm()
        assertEquals("drive", vm.addFromGallery("drive"))
        assertEquals(null, vm.addFromGallery("drive"))
        assertEquals(1, c.spaces.count { it.id == "drive" })
        assertEquals("Drive", c.spaces.last().name)
    }

    @Test fun slotFourAndToggles() {
        val vm = vm()
        vm.setDockSlot4(Slot.ForRole(Role.MAPS))
        assertEquals(Slot.ForRole(Role.MAPS), c.dock[3])
        vm.setDockEnabled(false); vm.setThreeFingerSwipe(false); vm.setHomeSpace("family")
        assertEquals(false, c.dockEnabled); assertEquals(false, c.threeFingerSwipe); assertEquals("family", c.homeSpaceId)
    }

    @Test fun swipeFingersDefaultsToTwoAndStaysInRange() {
        val vm = vm()
        assertEquals(2, c.swipeFingers)
        vm.setSwipeFingers(3); assertEquals(3, c.swipeFingers)
        vm.setSwipeFingers(7); assertEquals(3, c.swipeFingers)
        vm.setSwipeFingers(1); assertEquals(2, c.swipeFingers)
    }

    @Test fun addBlankAndDuplicate() {
        val vm = vm()
        val blank = vm.addSpace(duplicateOf = null)
        val copy = vm.addSpace(duplicateOf = "work")
        val spaces = c.spaces.associateBy { it.id }
        assertEquals("New Space", spaces.getValue(blank).name)
        assertEquals("Work copy", spaces.getValue(copy).name)
        assertEquals(spaces.getValue("work").pinned, spaces.getValue(copy).pinned)
        assertNotEquals(blank, copy)
    }

    @Test fun deleteLastShowsError() {
        val vm = vm()
        vm.deleteSpace("family")
        vm.deleteSpace("work")
        assertEquals(listOf("work"), c.spaces.map { it.id })
        assertEquals("Keep at least one Space", vm.message.value)
    }

    @Test fun exportThenImportRoundTrips() {
        val vm = vm()
        val out = ByteArrayOutputStream()
        vm.export { out }
        vm.setHomeSpace("family")
        vm.import { ByteArrayInputStream(out.toByteArray()) }
        assertEquals(start.homeSpaceId, c.homeSpaceId)
        assertEquals("Backup restored", vm.message.value)
    }

    @Test fun importErrorChangesNothing() {
        val vm = vm()
        vm.import { ByteArrayInputStream("not a zip".toByteArray()) }
        assertEquals(start, c)
        assertEquals("That file isn't a Spaces backup.", vm.message.value)
    }

    @Test fun backupRunsOnIoDispatcherNotMain() {
        val io = kotlinx.coroutines.test.StandardTestDispatcher()
        val vm = vm(io)
        vm.export { ByteArrayOutputStream() }
        assertEquals(null, vm.message.value) // nothing ran on the calling thread
        io.scheduler.advanceUntilIdle()
        assertEquals("Backup saved", vm.message.value)
    }

    @Test fun importAndDeleteReapplyEffects() {
        val vm = vm()
        val out = ByteArrayOutputStream(); vm.export { out }
        vm.import { ByteArrayInputStream(out.toByteArray()) }
        assertEquals(1, changes)
        vm.deleteSpace("family")
        assertEquals(2, changes)
    }

    @Test fun moveRuleUp() {
        val vm = vm()
        val ids = c.rules.map { it.id }
        vm.moveRule(ids[1], up = true)
        assertEquals(listOf(ids[1], ids[0]) + ids.drop(2), c.rules.map { it.id })
        vm.moveRule(ids[1], up = true) // already first
        assertEquals(ids[1], c.rules.first().id)
    }

    @Test fun setRuleEnabledFromSettings() {
        val id = c.rules.first().id
        vm().setRuleEnabled(id, true)
        assertEquals(true, c.rules.first { it.id == id }.enabled)
        vm().setRuleEnabled(id, false)
        assertEquals(false, c.rules.first { it.id == id }.enabled)
    }

    @Test fun doubleTapLockToggles() {
        vm().setDoubleTapLock(true)
        assertEquals(true, c.doubleTapLock)
        vm().setDoubleTapLock(false)
        assertEquals(false, c.doubleTapLock)
    }

    @Test fun headsUpMinutes() {
        vm().setHeadsUp(15)
        assertEquals(15, c.headsUpMinutes)
        vm().setHeadsUp(0)
        assertEquals(0, c.headsUpMinutes)
    }
}
