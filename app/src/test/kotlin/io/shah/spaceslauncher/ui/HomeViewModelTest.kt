package io.shah.spaceslauncher.ui

import io.shah.spaceslauncher.apps.AppCatalog
import io.shah.spaceslauncher.apps.FakeAppSource
import io.shah.spaceslauncher.apps.FakeAppSource.Companion.app
import io.shah.spaceslauncher.model.Presets
import io.shah.spaceslauncher.model.access
import io.shah.spaceslauncher.model.Role
import io.shah.spaceslauncher.model.RoleGroup
import io.shah.spaceslauncher.model.ThemeId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class HomeViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val insta = app("Instagram", pkg = "com.instagram.android")
    private val mail = app("Gmail", pkg = "com.google.android.gm")
    private val dialer = app("Phone", pkg = "com.dialer")
    private val camera = app("Camera")
    private val source = FakeAppSource(listOf(insta, mail, dialer, camera))
    private val effects = FakeEffects()

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    private var alarm: Long? = null
    private val tipCount = kotlinx.coroutines.flow.MutableStateFlow(0)
    private val notes = kotlinx.coroutines.flow.MutableStateFlow(emptyList<io.shah.spaceslauncher.notify.Note>())
    private fun note(app: io.shah.spaceslauncher.apps.InstalledApp, key: String = app.label) = io.shah.spaceslauncher.notify.Note(key, app.ref.pkg, "from ${app.label}", "hi", 1)
    private val notesOn: (io.shah.spaceslauncher.model.LauncherConfig) -> io.shah.spaceslauncher.model.LauncherConfig = { it.copy(notesOnHome = true) }

    private val recents = kotlinx.coroutines.flow.MutableStateFlow(emptyList<io.shah.spaceslauncher.model.AppRef>())
    private lateinit var store: FakeConfigRepository
    private val navs = mutableListOf<HomeViewModel.Nav>()
    private val tracked = mutableListOf<io.shah.spaceslauncher.analytics.Event>()

    private fun TestScope.vm(
        current: String = "work", vararg ids: String = arrayOf("work", "family", "routine", "focus", "sleep"),
        tweak: (io.shah.spaceslauncher.model.LauncherConfig) -> io.shah.spaceslauncher.model.LauncherConfig = { it },
    ): HomeViewModel {
        val config = tweak(Presets.initialConfig(ids.toSet(), ThemeId.MONO).copy(currentId = current))
        store = FakeConfigRepository(config)
        val vm = HomeViewModel(
            store = store,
            catalog = AppCatalog(source),
            roles = FakeRoles(
                mapOf(Role.MAIL to mail, Role.PHONE to dialer, Role.CAMERA to camera),
                mapOf(RoleGroup.SOCIAL to setOf("com.instagram.android")),
            ),
            effects = effects,
            clock = { testScheduler.currentTime },
            nextAlarm = { alarm },
            suggestionCount = tipCount,
            notes = notes,
            navigate = { navs += it },
            track = { tracked += it },
            recents = recents,
            recordRecent = { r -> recents.value = io.shah.spaceslauncher.model.Recents.push(recents.value, r) },
        )
        runCurrent()
        return vm
    }

    @Test fun bannerShowsReason() = runTest(dispatcher) {
        val vm = vm(current = "work") { it.copy(lastAuto = io.shah.spaceslauncher.model.AutoSwitch("work", "family", "weekday schedule", 0)) }
        assertEquals("Switched to Work · weekday schedule", vm.state.value!!.banner)
        advanceTimeBy(10 * 60_000L + 1); runCurrent()
        assertNull(vm.state.value!!.banner)
    }

    @Test fun bannerWordsForReturnsAndFocus() = runTest(dispatcher) {
        val back = vm(current = "family") { it.copy(lastAuto = io.shah.spaceslauncher.model.AutoSwitch("family", "work", "weekday schedule ended", 0)) }
        assertEquals("Back to Home · weekday schedule ended", back.state.value!!.banner)
        store.update { it.copy(lastAuto = io.shah.spaceslauncher.model.AutoSwitch("family", "focus", io.shah.spaceslauncher.model.AutoSwitch.FOCUS_DONE, 0)) }
        runCurrent()
        assertEquals("Focus done · back to Home", back.state.value!!.banner)
    }

    @Test fun bannerHidesAfterManualMove() = runTest(dispatcher) {
        val vm = vm(current = "work") { it.copy(lastAuto = io.shah.spaceslauncher.model.AutoSwitch("work", "family", "weekday schedule", 0)) }
        vm.onSelectSpace("routine"); runCurrent()
        assertNull(vm.state.value!!.banner)
    }

    @Test fun doubleTapLocksOnlyWhenTurnedOn() = runTest(dispatcher) {
        val off = vm()
        assertEquals(false, off.state.value!!.doubleTapLock)
        off.onDoubleTapHome(); runCurrent()
        assertEquals(emptyList<HomeViewModel.Nav>(), navs)
        val on = vm { it.copy(doubleTapLock = true) }
        assertEquals(true, on.state.value!!.doubleTapLock)
        on.onDoubleTapHome(); runCurrent()
        assertEquals(listOf<HomeViewModel.Nav>(HomeViewModel.Nav.Lock), navs)
    }

    @Test fun addPhotosAsksForTheCurrentSpacesPhotos() = runTest(dispatcher) {
        val vm = vm(current = "family")
        vm.onAddPhotos(); runCurrent()
        assertEquals(listOf<HomeViewModel.Nav>(HomeViewModel.Nav.AddPhotos("family")), navs)
    }

    @Test fun managePhotosOpensThisSpacesPhotos() = runTest(dispatcher) {
        val vm = vm(current = "family")
        vm.onManagePhotos(); runCurrent()
        assertEquals(listOf<HomeViewModel.Nav>(HomeViewModel.Nav.EditPhotos("family")), navs)
    }

    @Test fun undoReturns() = runTest(dispatcher) {
        val vm = vm(current = "work") { it.copy(lastAuto = io.shah.spaceslauncher.model.AutoSwitch("work", "family", "weekday schedule", 0)) }
        vm.onUndoSwitch(); runCurrent()
        assertEquals("family", store.config.value!!.currentId)
        assertNull(store.config.value!!.lastAuto)
        assertNull(vm.state.value!!.banner)
    }

    @Test fun dismissBanner() = runTest(dispatcher) {
        val vm = vm(current = "work") { it.copy(lastAuto = io.shah.spaceslauncher.model.AutoSwitch("work", "family", "weekday schedule", 0)) }
        vm.onDismissBanner(); runCurrent()
        assertEquals("work", store.config.value!!.currentId)
        assertNull(vm.state.value!!.banner)
    }

    @Test fun focusCountsDownFromEntry() = runTest(dispatcher) {
        val vm = vm(current = "focus") { it.copy(enteredAtMs = 0L + 1, previousId = "work") }
        advanceTimeBy(10 * 60_000L); runCurrent()
        val f = vm.state.value!!.focus!!
        assertEquals(50 * 60_000L, f.totalMs)
        assertEquals(1 + 50 * 60_000L, f.endsAtMs)
        assertTrue("left ${f.leftMs}", f.leftMs in 40 * 60_000L - 30_000L..40 * 60_000L + 1)
        assertEquals("Work", f.backTo)
    }

    @Test fun focusOverShowsDone() = runTest(dispatcher) {
        val vm = vm(current = "focus") { it.copy(enteredAtMs = 1, previousId = "work") }
        advanceTimeBy(60 * 60_000L); runCurrent()
        assertEquals(0L, vm.state.value!!.focus!!.leftMs)
    }

    @Test fun noFocusOutsideFocusSpace() = runTest(dispatcher) {
        val vm = vm(current = "work") { it.copy(enteredAtMs = 1) }
        assertEquals(null, vm.state.value!!.focus)
    }

    @Test fun endFocusGoesBack() = runTest(dispatcher) {
        val vm = vm(current = "focus") { it.copy(enteredAtMs = 1, previousId = "family", homeSpaceId = "work") }
        vm.onEndFocus(); runCurrent()
        assertEquals("family", store.config.value!!.currentId)
    }

    @Test fun endFocusWithoutPreviousGoesHome() = runTest(dispatcher) {
        val vm = vm(current = "focus") { it.copy(enteredAtMs = 1, previousId = null, homeSpaceId = "routine") }
        vm.onEndFocus(); runCurrent()
        assertEquals("routine", store.config.value!!.currentId)
    }

    @Test fun stateCarriesSuggestionCount() = runTest(dispatcher) {
        val vm = vm()
        tipCount.value = 3; runCurrent()
        assertEquals(3, vm.state.value!!.suggestionCount)
    }

    private fun TestScope.workPrefers(role: Role, app: io.shah.spaceslauncher.apps.InstalledApp) = vm(current = "work") { c ->
        c.copy(spaces = c.spaces.map { if (it.id == "work") it.copy(roleApps = mapOf(role to app.ref)) else it })
    }

    @Test fun preferredAppOpensForRoleSlot() = runTest(dispatcher) {
        val vm = workPrefers(Role.MAIL, camera)
        assertEquals(camera, vm.state.value!!.pinned.first())
    }

    @Test fun webSearchUsesPreferredBrowser() = runTest(dispatcher) {
        val vm = workPrefers(Role.BROWSER, camera)
        vm.onWebSearch("weather"); runCurrent()
        assertEquals(camera.ref.pkg, source.webBrowsers.last())
    }

    @Test fun feedSkipsHiddenAndPausedApps() = runTest(dispatcher) {
        // Work pauses social apps (Instagram); Family hides work mail.
        notes.value = listOf(note(insta), note(camera), note(mail))
        val vm = vm(current = "work", tweak = notesOn)
        assertEquals(listOf("from Camera", "from Gmail"), vm.state.value!!.notes.map { it.title })
    }

    @Test fun feedOffInSpaceWithoutFeed() = runTest(dispatcher) {
        notes.value = listOf(note(camera))
        val vm = vm(current = "focus", tweak = notesOn)
        assertEquals(emptyList<Any>(), vm.state.value!!.notes)
    }

    @Test fun nothingWhenNotesOff() = runTest(dispatcher) {
        notes.value = listOf(note(camera))
        val vm = vm(current = "work")
        assertEquals(emptyList<Any>(), vm.state.value!!.notes)
        assertEquals(emptyMap<String, Int>(), vm.state.value!!.badges)
    }

    @Test fun badgesCountByPackage() = runTest(dispatcher) {
        notes.value = listOf(note(camera, "1"), note(camera, "2"), note(mail, "3"))
        val vm = vm(current = "work", tweak = notesOn)
        assertEquals(mapOf(camera.ref.pkg to 2, mail.ref.pkg to 1), vm.state.value!!.badges)
    }

    @Test fun stateCarriesNextAlarm() = runTest(dispatcher) {
        alarm = 123_456L
        val vm = vm(current = "sleep")
        assertEquals(123_456L, vm.state.value!!.nextAlarmMs)
    }

    @Test fun pauseAppStartsCountdownWithSpaceSeconds() = runTest(dispatcher) {
        val vm = vm(current = "sleep")
        vm.onAppTap(insta)
        runCurrent()
        assertEquals(5, vm.state.value!!.pause!!.secondsLeft)
        advanceTimeBy(2_001)
        assertEquals(3, vm.state.value!!.pause!!.secondsLeft)
        assertTrue(source.launched.isEmpty())
    }

    @Test fun pauseRoleAppliesToSocialPackages() = runTest(dispatcher) {
        val vm = vm(current = "work")
        vm.onAppTap(insta)
        runCurrent()
        assertEquals(3, vm.state.value!!.pause!!.secondsLeft)
    }

    @Test fun pauseOpenOnlyAfterCountdown() = runTest(dispatcher) {
        val vm = vm(current = "sleep")
        vm.onAppTap(insta); runCurrent()
        vm.onPauseOpenNow(); runCurrent()
        assertTrue(source.launched.isEmpty())
        advanceTimeBy(5_001)
        assertEquals(0, vm.state.value!!.pause!!.secondsLeft)
        vm.onPauseOpenNow(); runCurrent()
        assertEquals(listOf(insta.ref), source.launched)
        assertNull(vm.state.value!!.pause)
    }

    @Test fun pauseCancelLaunchesNothing() = runTest(dispatcher) {
        val vm = vm(current = "sleep")
        vm.onAppTap(insta); runCurrent()
        vm.onPauseCancel(); advanceTimeBy(10_000)
        assertNull(vm.state.value!!.pause)
        assertTrue(source.launched.isEmpty())
    }

    @Test fun normalAppLaunchesImmediately() = runTest(dispatcher) {
        val vm = vm(current = "work")
        vm.onAppTap(camera); runCurrent()
        assertEquals(listOf(camera.ref), source.launched)
        assertNull(vm.state.value!!.pause)
    }

    @Test fun hiddenAppAppearsOnlyForExactSearch() = runTest(dispatcher) {
        val vm = vm(current = "focus") // focus hides everything not pinned
        vm.onQuery("insta"); runCurrent()
        assertEquals(emptyList<Any>(), vm.state.value!!.results)
        vm.onQuery("Instagram"); runCurrent()
        assertEquals(listOf(insta), vm.state.value!!.results)
        assertFalse(vm.state.value!!.allApps.contains(insta))
    }

    @Test fun unresolvedRoleLeavesNullSlot() = runTest(dispatcher) {
        val vm = vm(current = "work") // pinned MAIL, CALENDAR, CHAT, DOCS; only MAIL resolves
        assertEquals(listOf(mail, null, null, null), vm.state.value!!.pinned)
        assertEquals(listOf(dialer, null, camera), vm.state.value!!.dock) // PHONE, MESSAGES (none), CAMERA
    }

    @Test fun emptyPinnedShowsChooseApps() = runTest(dispatcher) {
        assertTrue(vm(current = "focus").state.value!!.showChooseApps)
        assertFalse(vm(current = "work").state.value!!.showChooseApps)
    }

    @Test fun onHomeClearsSearchAndPicker() = runTest(dispatcher) {
        val vm = vm()
        vm.onQuery("cam"); vm.onOpenPicker(); runCurrent()
        assertTrue(vm.state.value!!.pickerOpen)
        vm.onHome(); runCurrent()
        assertEquals("", vm.state.value!!.query)
        assertFalse(vm.state.value!!.pickerOpen)
    }

    @Test fun drawerOpensAndHomeClosesItAndClearsQuery() = runTest(dispatcher) {
        val vm = vm()
        vm.onOpenDrawer(); vm.onQuery("ca"); runCurrent()
        assertTrue(vm.state.value!!.drawerOpen)
        vm.onHome(); runCurrent()
        assertFalse(vm.state.value!!.drawerOpen)
        assertEquals("", vm.state.value!!.query)
    }

    @Test fun launchingAnAppClosesDrawer() = runTest(dispatcher) {
        val vm = vm()
        vm.onOpenDrawer(); runCurrent()
        vm.onAppTap(camera); runCurrent()
        assertFalse(vm.state.value!!.drawerOpen)
    }

    @Test fun switchingRunsLeaveThenEnterAndShowsHeld() = runTest(dispatcher) {
        effects.held = HeldSummary("Focus", 80)
        effects.hint = "Allow Do Not Disturb access to keep Sleep quiet"
        val vm = vm(current = "focus")
        vm.onSelectSpace("sleep"); runCurrent()
        assertEquals(listOf("leave:focus", "enter:sleep"), effects.log)
        assertEquals("sleep", vm.state.value!!.space.id)
        assertEquals(HeldSummary("Focus", 80), vm.state.value!!.held)
        assertEquals(effects.hint, vm.state.value!!.hint)
    }

    @Test fun selectingCurrentSpaceRunsNoEffects() = runTest(dispatcher) {
        val vm = vm(current = "work")
        vm.onSelectSpace("work"); runCurrent()
        assertTrue(effects.log.isEmpty())
    }

    @Test fun nextAndPreviousCycle() = runTest(dispatcher) {
        val vm = vm(current = "work")
        vm.onNextSpace(); runCurrent()
        assertEquals("family", vm.state.value!!.space.id)
        vm.onPreviousSpace(); vm.onPreviousSpace(); runCurrent()
        assertEquals("sleep", vm.state.value!!.space.id)
    }

    @Test fun gestureTipShowsOnceAfterFirstRun() = runTest(dispatcher) {
        val store = FakeConfigRepository(Presets.initialConfig(setOf("work", "family"), ThemeId.MONO).copy(firstRunDone = true))
        val vm = HomeViewModel(store, AppCatalog(source), FakeRoles(), effects, clock = { testScheduler.currentTime })
        runCurrent()
        assertEquals(HomeViewModel.gestureTip(2), vm.state.value!!.hint)
        vm.onDismissHint(); runCurrent()
        assertEquals(true, store.config.value!!.gestureHintShown)
        assertEquals(null, vm.state.value!!.hint)
    }

    @Test fun noGestureTipBeforeFirstRunOrWhenSwipeOff() = runTest(dispatcher) {
        val store = FakeConfigRepository(Presets.initialConfig(setOf("work"), ThemeId.MONO).copy(firstRunDone = true, threeFingerSwipe = false))
        val vm = HomeViewModel(store, AppCatalog(source), FakeRoles(), effects, clock = { testScheduler.currentTime })
        runCurrent()
        assertEquals(null, vm.state.value!!.hint)
    }

    @Test fun appThatFailsToOpenSaysSo() = runTest(dispatcher) {
        val vm = vm()
        source.launchResult = false
        vm.onAppTap(mail); runCurrent()
        assertEquals("Couldn't open Gmail", vm.state.value!!.hint)
    }

    @Test fun webSearchHandsTheWordsToTheBrowserAndClosesSearch() = runTest(dispatcher) {
        val vm = vm()
        vm.onOpenDrawer(); vm.onQuery("weather"); runCurrent()
        vm.onWebSearch("weather"); runCurrent()
        assertEquals(listOf("weather"), source.webSearches)
        assertEquals(false, vm.state.value!!.drawerOpen)
        assertEquals("", vm.state.value!!.query)
    }

    @Test fun webSearchWithNoBrowserSaysSo() = runTest(dispatcher) {
        val vm = vm()
        source.webResult = false
        vm.onWebSearch("weather"); runCurrent()
        assertEquals("No app on this phone can search the web", vm.state.value!!.hint)
    }

    @Test fun usageEventsNameTheSurfaceNeverTheApp() = runTest(dispatcher) {
        val vm = vm(current = "work")
        vm.onAppTap(mail); runCurrent()
        vm.onOpenDrawer()
        vm.onAppTap(mail); runCurrent()
        vm.onQuery("gm")
        vm.onAppTap(mail); runCurrent()
        vm.onWebSearch("weather"); runCurrent()
        val style = vm.state.value!!.space.access.name.lowercase()
        assertEquals(
            listOf(
                io.shah.spaceslauncher.analytics.Event("app_opened", mapOf("surface" to "home", "style" to style)),
                io.shah.spaceslauncher.analytics.Event("app_list_opened", mapOf("style" to style)),
                io.shah.spaceslauncher.analytics.Event("app_opened", mapOf("surface" to "list", "style" to style)),
                io.shah.spaceslauncher.analytics.Event("app_opened", mapOf("surface" to "search", "style" to style)),
                io.shah.spaceslauncher.analytics.Event("search_used", mapOf("target" to "web")),
            ),
            tracked,
        )
        assertTrue(tracked.all(io.shah.spaceslauncher.analytics.Privacy::allows))
    }

    @Test fun pauseOutcomeIsTracked() = runTest(dispatcher) {
        val vm = vm(current = "sleep")
        vm.onAppTap(insta); runCurrent()
        vm.onPauseCancel(); runCurrent()
        vm.onAppTap(insta); runCurrent()
        advanceTimeBy(5_001)
        vm.onPauseOpenNow(); runCurrent()
        assertEquals(listOf("cancelled", "opened"), tracked.filter { it.name == "pause_shown" }.map { it.props["outcome"] })
    }

    @Test fun stateCarriesMovingBackgrounds() = runTest(dispatcher) {
        assertEquals(true, vm().state.value!!.liveBackgrounds)
        assertEquals(false, vm(tweak = { it.copy(liveBackgrounds = false) }).state.value!!.liveBackgrounds)
    }

    // ---- recent apps ----

    @Test fun openingAnAppPutsItFirstAmongTheRecent() = runTest(dispatcher) {
        val vm = vm(current = "family")
        vm.onAppTap(mail); runCurrent()
        vm.onAppTap(camera); runCurrent()
        assertEquals(listOf("Camera", "Gmail"), vm.state.value!!.recent.map { it.label })
    }

    @Test fun anAppThatFailedToOpenIsNotRemembered() = runTest(dispatcher) {
        val vm = vm(current = "family")
        source.launchResult = false
        vm.onAppTap(mail); runCurrent()
        assertEquals(emptyList<String>(), vm.state.value!!.recent.map { it.label })
    }

    @Test fun anAppOpenedAfterThePauseIsRemembered() = runTest(dispatcher) {
        val vm = vm(current = "work")
        vm.onAppTap(insta); runCurrent()
        assertEquals(emptyList<String>(), vm.state.value!!.recent.map { it.label })
        advanceTimeBy(3_500); runCurrent()
        vm.onPauseOpenNow(); runCurrent()
        assertEquals(listOf("Instagram"), vm.state.value!!.recent.map { it.label })
    }

    @Test fun aHiddenAppDoesNotShowAmongTheRecent() = runTest(dispatcher) {
        val vm = vm(current = "family")
        vm.onAppTap(insta); runCurrent()
        store.update { c -> c.copy(spaces = c.spaces.map { if (it.id == "family") it.copy(hidden = setOf(insta.ref)) else it }) }
        runCurrent()
        assertEquals(emptyList<String>(), vm.state.value!!.recent.map { it.label })
    }

    @Test fun atMostSixAreShownNewestFirst() = runTest(dispatcher) {
        val many = (1..9).map { app("App$it") }
        source.apps = source.apps + many
        val vm = vm(current = "family")
        source.changed(); runCurrent()
        many.forEach { vm.onAppTap(it); runCurrent() }
        assertEquals(listOf("App9", "App8", "App7", "App6", "App5", "App4"), vm.state.value!!.recent.map { it.label })
    }

    // ---- search: keyboard and the Search key ----

    @Test fun tappingSearchOpensTheListWithTheKeyboard() = runTest(dispatcher) {
        val vm = vm()
        vm.onOpenSearch(); runCurrent()
        assertTrue(vm.state.value!!.drawerOpen)
        assertTrue(vm.state.value!!.focusSearch)
    }

    @Test fun swipingUpOpensTheListWithoutTheKeyboard() = runTest(dispatcher) {
        val vm = vm()
        vm.onOpenDrawer(); runCurrent()
        assertTrue(vm.state.value!!.drawerOpen)
        assertFalse(vm.state.value!!.focusSearch)
    }

    @Test fun goingHomeDropsTheKeyboardRequest() = runTest(dispatcher) {
        val vm = vm()
        vm.onOpenSearch(); vm.onHome(); runCurrent()
        assertFalse(vm.state.value!!.focusSearch)
        vm.onOpenDrawer(); runCurrent()
        assertFalse(vm.state.value!!.focusSearch)
    }

    @Test fun theSearchKeySearchesTheWebWhenNoAppMatches() = runTest(dispatcher) {
        val vm = vm()
        vm.onQuery("weather in pune"); runCurrent()
        vm.onSubmitSearch(); runCurrent()
        assertEquals(listOf("weather in pune"), source.webSearches)
        assertFalse(vm.state.value!!.drawerOpen)
    }

    @Test fun theSearchKeyOpensAnAppTypedByName() = runTest(dispatcher) {
        val vm = vm(current = "family")
        vm.onQuery("gmail"); runCurrent()
        vm.onSubmitSearch(); runCurrent()
        assertEquals(listOf(mail.ref), source.launched)
        assertEquals(emptyList<String>(), source.webSearches)
    }

    @Test fun theSearchKeyDoesNothingWhenWebSearchIsOffAndNothingMatches() = runTest(dispatcher) {
        val vm = vm { c -> c.copy(spaces = c.spaces.map { it.copy(search = it.search.copy(web = false)) }) }
        vm.onQuery("weather in pune"); runCurrent()
        vm.onSubmitSearch(); runCurrent()
        assertEquals(emptyList<String>(), source.webSearches)
        assertEquals("weather in pune", vm.state.value!!.query)
    }
}
