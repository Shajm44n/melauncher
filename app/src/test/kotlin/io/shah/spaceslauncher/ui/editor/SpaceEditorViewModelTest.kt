package io.shah.spaceslauncher.ui.editor

import io.shah.spaceslauncher.model.SearchBar
import io.shah.spaceslauncher.model.SearchStyle
import io.shah.spaceslauncher.model.AppRef
import io.shah.spaceslauncher.model.Presets
import io.shah.spaceslauncher.model.QuietRule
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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SpaceEditorViewModelTest {
    private val store = FakeConfigRepository(Presets.initialConfig(setOf("work", "family"), ThemeId.GLASS))
    private val space get() = store.config.value!!.spaces.first { it.id == "work" }
    private var changes = 0
    private fun vm(id: String = "work") = SpaceEditorViewModel(store, id, onChanged = { changes++ })

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun soundModeAndRingtone() {
        val vm = vm()
        vm.setSoundMode(io.shah.spaceslauncher.model.SoundMode.SILENT)
        vm.setRingtone("content://tone/1")
        assertEquals(io.shah.spaceslauncher.model.SoundRule(io.shah.spaceslauncher.model.SoundMode.SILENT, "content://tone/1"), store.config.value!!.spaces.first { it.id == "work" }.sound)
        vm.setRingtone(null)
        assertEquals(null, store.config.value!!.spaces.first { it.id == "work" }.sound.ringtone)
    }

    private val rules get() = store.config.value!!.rules

    @Test fun addScheduleRule() {
        vm().addSchedule(setOf(6, 7), 10 * 60, 14 * 60)
        val r = rules.last()
        assertEquals("work", r.spaceId)
        assertEquals(io.shah.spaceslauncher.model.Trigger.Schedule(setOf(6, 7), 600, 840), r.trigger)
        assertEquals(true, r.enabled)
        assertEquals(rules.size, rules.map { it.id }.distinct().size)
    }

    @Test fun addScheduleRejectsNoDays() {
        val before = rules
        vm().addSchedule(emptySet(), 600, 840)
        assertEquals(before, rules)
    }

    @Test fun addBluetoothAndWifi() {
        val vm = vm()
        vm.addBluetooth("AA:BB", "Car")
        vm.addWifi("  Office  ")
        assertEquals(listOf(io.shah.spaceslauncher.model.Trigger.Bluetooth("AA:BB", "Car"), io.shah.spaceslauncher.model.Trigger.Wifi("Office")), rules.take(2).map { it.trigger })
    }

    @Test fun deviceRulesGoAboveSchedulesNewSchedulesLast() {
        val vm = vm()
        vm.addWifi("Office")
        assertEquals(io.shah.spaceslauncher.model.Trigger.Wifi("Office"), rules.first().trigger)
        vm.addSchedule(setOf(6), 600, 660)
        assertEquals(io.shah.spaceslauncher.model.Trigger.Schedule(setOf(6), 600, 660), rules.last().trigger)
    }

    @Test fun toggleRule() {
        val vm = vm()
        vm.setRuleEnabled("work-weekdays", true)
        assertEquals(true, rules.first { it.id == "work-weekdays" }.enabled)
        vm.setRuleEnabled("family-evenings", true) // another Space's rule: not this editor's to change
        assertEquals(false, rules.first { it.id == "family-evenings" }.enabled)
    }

    @Test fun deleteRule() {
        vm().deleteRule("work-weekdays")
        assertEquals(listOf("family-evenings"), rules.map { it.id })
    }

    @Test fun rulesOfThisSpace() {
        assertEquals(listOf("work-weekdays"), vm().rules.value.map { it.id })
    }

    @Test fun setAppAccess() {
        vm().setAppAccess(io.shah.spaceslauncher.model.AppAccess.WHEEL)
        assertEquals(io.shah.spaceslauncher.model.AppAccess.WHEEL, store.config.value!!.spaces.first { it.id == "work" }.appAccess)
    }

    @Test fun iconPackPerSpace() {
        val vm = vm()
        vm.setIconPack("com.pack")
        assertEquals("com.pack", store.config.value!!.spaces.first { it.id == "work" }.iconPack)
        vm.setIconPack(null)
        assertEquals(null, store.config.value!!.spaces.first { it.id == "work" }.iconPack)
    }

    @Test fun feedToggle() {
        vm().setFeed(false)
        assertEquals(false, store.config.value!!.spaces.first { it.id == "work" }.feed)
    }

    @Test fun setPreferredApp() {
        val vm = vm()
        val ref = io.shah.spaceslauncher.model.AppRef("com.brave", "a")
        vm.setPreferredApp(io.shah.spaceslauncher.model.Role.BROWSER, ref)
        assertEquals(mapOf(io.shah.spaceslauncher.model.Role.BROWSER to ref), store.config.value!!.spaces.first { it.id == "work" }.roleApps)
        vm.setPreferredApp(io.shah.spaceslauncher.model.Role.BROWSER, null)
        assertEquals(emptyMap<Any, Any>(), store.config.value!!.spaces.first { it.id == "work" }.roleApps)
    }

    @Test fun renameTrimsAndRejectsBlank() {
        val vm = vm()
        vm.rename("  Office  ")
        assertEquals("Office", space.name)
        vm.rename("   ")
        assertEquals("Office", space.name)
        assertEquals("Give this Space a name", vm.error.value)
    }

    @Test fun pinnedMaxEight() {
        val vm = vm()
        repeat(12) { vm.addPinned(Slot.Fixed(AppRef("p$it", "A"))) }
        assertEquals(8, space.pinned.size)
        assertEquals("Up to 8 apps", vm.error.value)
    }

    @Test fun addPinnedIgnoresDuplicateAndMoveAndRemoveWork() {
        val vm = vm()
        val before = space.pinned
        vm.addPinned(before.first())
        assertEquals(before, space.pinned)
        vm.movePinned(0, before.lastIndex)
        assertEquals(before.drop(1) + before.first(), space.pinned)
        vm.removePinned(0)
        assertEquals(before.size - 1, space.pinned.size)
    }

    @Test fun pauseSecondsClampedOneToTen() {
        val vm = vm()
        vm.setPauseSeconds(0); assertEquals(1, space.pauseSeconds)
        vm.setPauseSeconds(42); assertEquals(10, space.pauseSeconds)
        vm.setPauseSeconds(5); assertEquals(5, space.pauseSeconds)
    }

    @Test fun searchIsSetPerSpace() {
        val vm = vm()
        vm.setSearchBar(SearchBar.TOP)
        vm.setSearchHint("  Find work  ")
        vm.setWebSearch(false)
        assertEquals(SearchStyle(SearchBar.TOP, "Find work", web = false), space.search)
        vm.setSearchHint("x".repeat(80)); assertEquals(40, space.search.hint.length)
        // Other Spaces keep their own search.
        assertEquals(Presets.builtIn().first { it.id == "family" }.search, store.config.value!!.spaces.first { it.id == "family" }.search)
    }

    @Test fun deleteLastShowsError() {
        val store = FakeConfigRepository(Presets.initialConfig(setOf("work"), ThemeId.GLASS))
        val vm = SpaceEditorViewModel(store, "work")
        vm.delete()
        assertEquals(1, store.config.value!!.spaces.size)
        assertEquals("Keep at least one Space", vm.error.value)
    }

    @Test fun deleteRemovesSpace() {
        val vm = vm("family")
        vm.delete()
        assertEquals(listOf("work"), store.config.value!!.spaces.map { it.id })
        assertEquals(true, vm.deleted.value)
    }

    @Test fun setDockOverrideNullRestoresDefault() {
        val vm = vm()
        vm.setDockOverride(listOf(Slot.ForRole(Role.MAPS)))
        vm.setDockOverride(null)
        assertNull(space.dockOverride)
    }

    @Test fun dockOverrideKeepsPhoneFirst() {
        val vm = vm()
        vm.setDockOverride(listOf(Slot.ForRole(Role.MAPS), Slot.ForRole(Role.PHONE), Slot.ForRole(Role.MUSIC), Slot.ForRole(Role.CAMERA), Slot.ForRole(Role.NEWS)))
        assertEquals(listOf(Role.PHONE, Role.MAPS, Role.MUSIC, Role.CAMERA), space.dockOverride!!.map { (it as Slot.ForRole).role })
    }

    @Test fun themeQuietAllowHiddenPauseAndIcons() {
        val vm = vm()
        val ref = AppRef("x", "A")
        vm.setTheme(ThemeId.ART); vm.setQuiet(true); vm.setAllow(QuietRule.Allow.NONE)
        vm.toggleHidden(ref); vm.togglePause(ref); vm.setIconOverride("x", Role.MUSIC)
        assertEquals(ThemeId.ART, space.theme)
        assertEquals(QuietRule(true, QuietRule.Allow.NONE), space.quiet)
        assertEquals(setOf(ref), space.hidden)
        assertEquals(setOf(ref), space.pauseApps)
        assertEquals(mapOf("x" to "MUSIC"), space.iconOverrides)
        vm.toggleHidden(ref); vm.setIconOverride("x", null)
        assertEquals(emptySet<AppRef>(), space.hidden)
        assertEquals(emptyMap<String, String>(), space.iconOverrides)
    }

    @Test fun quietWallpaperThemeAndDeleteReapplyEffects() {
        val vm = vm("family")
        vm.setQuiet(true); vm.setAllow(QuietRule.Allow.NONE); vm.setTheme(ThemeId.BLACK)
        vm.setWallpaper(io.shah.spaceslauncher.model.WallpaperSpec.ThemeArt)
        assertEquals(4, changes)
        vm.rename("Home")
        assertEquals(4, changes) // a name change needs no effects
        vm.delete()
        assertEquals(5, changes)
    }

    @Test fun failedPhotoSaysSo() {
        val vm = vm()
        vm.photoFailed()
        assertEquals("Couldn't use that photo", vm.error.value)
    }

    @Test fun unpausingAGroupAppKeepsTheRestAsExplicitApps() = kotlinx.coroutines.test.runTest {
        val vm = vm("work")
        val insta = io.shah.spaceslauncher.model.AppRef("com.instagram.android", "Main")
        val yt = io.shah.spaceslauncher.model.AppRef("com.google.android.youtube", "Main")
        vm.unpause(insta, fromGroups = setOf(insta, yt))
        val work = store.config.value!!.spaces.first { it.id == "work" }
        org.junit.Assert.assertEquals(setOf(yt), work.pauseApps)
        org.junit.Assert.assertEquals(emptySet<io.shah.spaceslauncher.model.RoleGroup>(), work.pauseRoles)
    }

    @Test fun unpausingAnExplicitAppLeavesTheGroup() = kotlinx.coroutines.test.runTest {
        val vm = vm("work")
        val wa = io.shah.spaceslauncher.model.AppRef("com.whatsapp", "Main")
        vm.togglePause(wa)
        vm.unpause(wa, fromGroups = emptySet())
        val work = store.config.value!!.spaces.first { it.id == "work" }
        org.junit.Assert.assertEquals(emptySet<io.shah.spaceslauncher.model.AppRef>(), work.pauseApps)
        org.junit.Assert.assertEquals(setOf(io.shah.spaceslauncher.model.RoleGroup.SOCIAL), work.pauseRoles)
    }

    @Test fun photosAreAddedInOrderUpToTwelve() {
        val vm = vm("family")
        vm.addPhotos(listOf("a.jpg", "b.jpg"))
        vm.addPhotos((1..15).map { "p$it.jpg" })
        val photos = store.config.value!!.spaces.first { it.id == "family" }.photos
        assertEquals(SpaceEditorViewModel.MAX_PHOTOS, photos.size)
        assertEquals(listOf("a.jpg", "b.jpg", "p1.jpg"), photos.take(3))
    }

    @Test fun aPhotoCanBeTakenOutOrMadeFirst() {
        val vm = vm("family")
        vm.addPhotos(listOf("a.jpg", "b.jpg", "c.jpg"))
        vm.removePhoto("b.jpg")
        vm.photoFirst("c.jpg")
        assertEquals(listOf("c.jpg", "a.jpg"), store.config.value!!.spaces.first { it.id == "family" }.photos)
    }

    @Test fun widgetsAreAddedUpToFour() {
        val vm = vm("family")
        val removed = (1..5).mapNotNull { vm.addWidget(io.shah.spaceslauncher.model.WidgetRef(it, "com.x/.W$it", 180)) }
        assertEquals(listOf(1, 2, 3, 4), store.config.value!!.spaces.first { it.id == "family" }.widgets.map { it.id })
        // The fifth doesn't fit: its id comes back so the caller can free it.
        assertEquals(listOf(5), removed)
    }

    @Test fun aWidgetCanBeResizedMovedAndRemoved() {
        val vm = vm("family")
        vm.addWidget(io.shah.spaceslauncher.model.WidgetRef(1, "a/.A", 180)); vm.addWidget(io.shah.spaceslauncher.model.WidgetRef(2, "b/.B", 180))
        vm.setWidgetHeight(1, 270)
        vm.moveWidgetUp(2)
        assertEquals(listOf(2 to 180, 1 to 270), store.config.value!!.spaces.first { it.id == "family" }.widgets.map { it.id to it.heightDp })
        vm.removeWidget(2)
        assertEquals(listOf(1), store.config.value!!.spaces.first { it.id == "family" }.widgets.map { it.id })
    }

    @Test fun timeOfDayPhotosCanBeSwitchedOff() {
        val vm = vm("family")
        vm.setTimePhotos(false)
        assertEquals(false, store.config.value!!.spaces.first { it.id == "family" }.timePhotos)
    }

    @Test fun worksSkyCanBeSwitchedOff() {
        val vm = vm("work")
        vm.setDrawnSky(false)
        assertEquals(false, store.config.value!!.spaces.first { it.id == "work" }.drawnSky)
    }
}
