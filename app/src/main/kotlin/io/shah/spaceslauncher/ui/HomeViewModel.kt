package io.shah.spaceslauncher.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.shah.spaceslauncher.apps.AppCatalog
import io.shah.spaceslauncher.control.SpaceController
import io.shah.spaceslauncher.apps.InstalledApp
import io.shah.spaceslauncher.apps.RoleLookup
import io.shah.spaceslauncher.data.ConfigRepository
import io.shah.spaceslauncher.effects.SpaceEffects
import io.shah.spaceslauncher.model.AppFilter
import io.shah.spaceslauncher.model.LauncherConfig
import io.shah.spaceslauncher.model.Space
import io.shah.spaceslauncher.model.access
import io.shah.spaceslauncher.model.effectiveDock
import io.shah.spaceslauncher.switching.SpaceSwitcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class HomeViewModel(
    private val store: ConfigRepository,
    private val catalog: AppCatalog,
    private val roles: RoleLookup,
    private val effects: SpaceEffects,
    private val clock: () -> Long = System::currentTimeMillis,
    private val navigate: (Nav) -> Unit = {},
    private val controller: SpaceController = SpaceController(store, effects, clock),
    /** When the next system alarm rings, read on every state build. */
    private val nextAlarm: () -> Long? = { null },
    /** How many usage suggestions wait in Settings. */
    private val suggestionCount: kotlinx.coroutines.flow.Flow<Int> = kotlinx.coroutines.flow.flowOf(0),
    /** The phone's current notifications (empty without notification access). */
    private val notes: kotlinx.coroutines.flow.Flow<List<io.shah.spaceslauncher.notify.Note>> = kotlinx.coroutines.flow.flowOf(emptyList()),
    /** Opens what a notification opens; false if it can't. */
    private val openNote: (String) -> Boolean = { false },
    /** Opt-in usage stats (see analytics.Privacy): which surface and style, never which app. */
    private val track: (io.shah.spaceslauncher.analytics.Event) -> Unit = {},
    /** The apps opened last, newest first (kept on the phone), and how to add one. */
    private val recents: kotlinx.coroutines.flow.Flow<List<io.shah.spaceslauncher.model.AppRef>> = kotlinx.coroutines.flow.flowOf(emptyList()),
    private val recordRecent: (io.shah.spaceslauncher.model.AppRef) -> Unit = {},
) : ViewModel(), HomeActions {

    companion object {
        fun gestureTip(fingers: Int) = "Tip: swipe with ${if (fingers == 3) "three" else "two"} fingers to change Space"
        const val FOCUS_TICK_MS = 30_000L
        const val BANNER_MS = 10 * 60_000L
    }

    sealed interface Nav {
        data class EditSpace(val id: String) : Nav
        data object Settings : Nav
        data object Lock : Nav
        /** Pick photos for this Space's home (the photo picker, then they're added to [id]). */
        data class AddPhotos(val id: String) : Nav
        /** The Space editor, opened at its photos. */
        data class EditPhotos(val id: String) : Nav
    }

    private data class Ephemeral(
        val query: String = "",
        val pause: PauseState? = null,
        val held: HeldSummary? = null,
        val pickerOpen: Boolean = false,
        val drawerOpen: Boolean = false,
        val focusSearch: Boolean = false,
        val hint: String? = null,
    )

    private val eph = MutableStateFlow(Ephemeral())
    /** Bumped while a Focus timer runs, so the time left moves on. */
    private val tick = MutableStateFlow(0)
    private var pauseJob: Job? = null

    init {
        viewModelScope.launch {
            store.config.map { c -> c?.let { focusEnd(it) } }.distinctUntilChanged().collectLatest { end ->
                while (end != null && clock() < end) {
                    delay(minOf(FOCUS_TICK_MS, end - clock()))
                    tick.update { it + 1 }
                }
            }
        }
        // Hide the banner when its time is up.
        viewModelScope.launch {
            store.config.map { it?.lastAuto?.atMs }.distinctUntilChanged().collectLatest { at ->
                if (at != null && clock() < at + BANNER_MS) { delay(at + BANNER_MS - clock()); tick.update { it + 1 } }
            }
        }
        viewModelScope.launch {
            controller.outcomes.collect { o ->
                pauseJob?.cancel()
                eph.value = Ephemeral(held = o.held, hint = o.hint)
            }
        }
    }

    val state: StateFlow<HomeUiState?> =
        combine(store.config, catalog.apps, eph, combine(tick, suggestionCount, notes, ::Triple), recents) { c, apps, e, (_, tips, list), recent ->
            c?.let { build(it, apps, e, recent).let { s -> withNotes(s, c, list).copy(suggestionCount = tips) } }
        }
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private fun build(c: LauncherConfig, apps: List<InstalledApp>, e: Ephemeral, recent: List<io.shah.spaceslauncher.model.AppRef>): HomeUiState {
        val space = SpaceSwitcher.current(c)
        val roleFor = { r: io.shah.spaceslauncher.model.Role -> space.roleApps[r]?.let(catalog::find) ?: roles.appFor(r) }
        val resolve = { slot: io.shah.spaceslauncher.model.Slot -> catalog.resolve(slot, roleFor) }
        val hiddenPkgs = space.hiddenRoles.flatMapTo(mutableSetOf()) { roles.packagesFor(it) }
        val pinned = space.pinned.map(resolve)
        val pinnedRefs = pinned.mapNotNullTo(mutableSetOf()) { it?.ref }
        val visible = AppFilter.visible(apps, space, pinnedRefs, hiddenPkgs) { it.ref }
        return HomeUiState(
            nextAlarmMs = runCatching { nextAlarm() }.getOrNull(),
            focus = focusEnd(c)?.let { end ->
                val back = (c.previousId?.takeIf { it != space.id } ?: c.homeSpaceId.takeIf { it != space.id })
                FocusState(space.focusMinutes * 60_000L, (end - clock()).coerceAtLeast(0), end, c.spaces.firstOrNull { it.id == back }?.name)
            },
            space = space,
            spaces = c.spaces,
            pinned = pinned,
            dock = if (c.dockEnabled) space.effectiveDock(c).map(resolve) else emptyList(),
            allApps = visible,
            recent = io.shah.spaceslauncher.model.Recents.shown(recent, visible, { it.ref }),
            query = e.query,
            results = AppFilter.search(apps, space, e.query, hiddenPkgs, { it.label }, { it.ref }, pinnedRefs),
            pause = e.pause,
            held = e.held,
            pickerOpen = e.pickerOpen,
            drawerOpen = e.drawerOpen,
            focusSearch = e.focusSearch,
            hint = e.hint ?: gestureTip(c.swipeFingers).takeIf { c.firstRunDone && c.threeFingerSwipe && !c.gestureHintShown },
            showChooseApps = space.pinned.isEmpty(),
            pauseApps = apps.filter { isPauseApp(it, space) }.mapTo(mutableSetOf()) { it.ref },
            threeFingerSwipe = c.threeFingerSwipe,
            swipeFingers = c.swipeFingers,
            doubleTapLock = c.doubleTapLock,
            liveBackgrounds = c.liveBackgrounds,
            banner = banner(c),
        )
    }

    /** The feed (visible, not paused apps, up to three) and badges, when notifications on home are on. */
    private fun withNotes(s: HomeUiState, c: LauncherConfig, list: List<io.shah.spaceslauncher.notify.Note>): HomeUiState {
        if (!c.notesOnHome || list.isEmpty()) return s
        val onHome = (s.allApps + s.pinned.filterNotNull() + s.dock.filterNotNull()).mapTo(mutableSetOf()) { it.ref.pkg }
        val paused = s.pauseApps.mapTo(mutableSetOf()) { it.pkg }
        val shown = list.filter { it.pkg in onHome && it.pkg !in paused }
        return s.copy(
            notes = if (s.space.feed) shown.take(3) else emptyList(),
            badges = shown.groupingBy { it.pkg }.eachCount(),
        )
    }

    override fun onNoteTap(note: io.shah.spaceslauncher.notify.Note) {
        if (openNote(note.key)) return
        catalog.findPackage(note.pkg)?.let { onAppTap(it) }
    }

    private fun focusEnd(c: LauncherConfig): Long? = SpaceSwitcher.focusEnd(c)

    override fun onEndFocus() = switchTo { c -> SpaceSwitcher.select(c, SpaceSwitcher.focusBack(c)) }

    /** "Switched to Work · weekday schedule", for [BANNER_MS] after an automatic switch, while still there. */
    private fun banner(c: LauncherConfig): String? {
        val a = c.lastAuto?.takeIf { it.toId == c.currentId && clock() - it.atMs < BANNER_MS } ?: return null
        val to = c.spaces.firstOrNull { it.id == a.toId }?.name ?: return null
        return when {
            a.reason == io.shah.spaceslauncher.model.AutoSwitch.FOCUS_DONE -> "Focus done · back to $to"
            a.reason.endsWith(" ended") -> "Back to $to · ${a.reason}"
            else -> "Switched to $to · ${a.reason}"
        }
    }

    /** Go back to where the automatic switch came from; it holds like any manual switch. */
    override fun onUndoSwitch() {
        viewModelScope.launch {
            val a = store.config.first()?.lastAuto ?: return@launch
            controller.select(a.fromId)
            store.update { it.copy(lastAuto = null) }
        }
    }

    override fun onDismissBanner() {
        viewModelScope.launch { store.update { it.copy(lastAuto = null) } }
    }

    private fun isPauseApp(app: InstalledApp, space: Space) =
        app.ref in space.pauseApps || space.pauseRoles.any { app.ref.pkg in roles.packagesFor(it) }

    private fun styleCode() = state.value?.space?.access?.name?.lowercase() ?: "unknown"
    private fun event(name: String, vararg props: Pair<String, Any>) = track(io.shah.spaceslauncher.analytics.Event(name, mapOf(*props)))

    override fun onAppTap(app: InstalledApp) {
        val space = state.value?.space ?: return
        val e = eph.value
        val surface = if (e.query.isNotBlank()) "search" else if (e.drawerOpen) "list" else "home"
        if (!isPauseApp(app, space)) {
            event("app_opened", "surface" to surface, "style" to styleCode())
            eph.update { it.copy(drawerOpen = false, focusSearch = false, query = "") }
            if (catalog.launch(app)) recordRecent(app.ref) else eph.update { it.copy(hint = "Couldn't open ${app.label}") }
            return
        }
        pauseJob?.cancel()
        pauseJob = viewModelScope.launch {
            for (s in space.pauseSeconds downTo 1) {
                eph.update { it.copy(pause = PauseState(app, s)) }
                delay(1_000)
            }
            eph.update { it.copy(pause = PauseState(app, 0)) }
        }
    }

    override fun onPauseCancel() {
        if (eph.value.pause != null) event("pause_shown", "outcome" to "cancelled")
        pauseJob?.cancel()
        eph.update { it.copy(pause = null) }
    }

    override fun onPauseOpenNow() {
        val p = eph.value.pause ?: return
        if (p.secondsLeft > 0) return
        event("pause_shown", "outcome" to "opened")
        eph.update { it.copy(pause = null, drawerOpen = false, focusSearch = false, query = "") }
        if (catalog.launch(p.app)) recordRecent(p.app.ref) else eph.update { it.copy(hint = "Couldn't open ${p.app.label}") }
    }

    override fun onQuery(q: String) = eph.update { it.copy(query = q) }

    override fun onSelectSpace(id: String) = switchTo { SpaceSwitcher.select(it, id) }
    override fun onNextSpace() = switchTo(SpaceSwitcher::next)
    override fun onPreviousSpace() = switchTo(SpaceSwitcher::previous)

    private fun switchTo(transform: (LauncherConfig) -> LauncherConfig) {
        viewModelScope.launch { controller.switch(transform) }
    }

    override fun onOpenPicker() = eph.update { it.copy(pickerOpen = true) }
    override fun onOpenDrawer() {
        if (!eph.value.drawerOpen) event("app_list_opened", "style" to styleCode())
        eph.update { it.copy(drawerOpen = true, focusSearch = false) }
    }
    override fun onOpenSearch() {
        if (!eph.value.drawerOpen) event("app_list_opened", "style" to styleCode())
        eph.update { it.copy(drawerOpen = true, focusSearch = true) }
    }

    override fun onSubmitSearch() {
        val s = state.value ?: return
        when (val r = io.shah.spaceslauncher.model.SearchSubmit.decide(s.query, s.results, { it.label }, s.space.search.web)) {
            is io.shah.spaceslauncher.model.SearchSubmit.Open -> onAppTap(r.app)
            is io.shah.spaceslauncher.model.SearchSubmit.Web -> onWebSearch(r.query)
            io.shah.spaceslauncher.model.SearchSubmit.Skip -> {}
        }
    }
    override fun onClosePicker() = eph.update { it.copy(pickerOpen = false) }
    override fun onDismissHeld() = eph.update { it.copy(held = null) }
    override fun onDismissHint() {
        if (eph.value.hint == null && state.value?.hint?.startsWith("Tip: swipe with") == true) {
            viewModelScope.launch { store.update { it.copy(gestureHintShown = true) } }
        }
        eph.update { it.copy(hint = null) }
    }

    override fun onHome() {
        pauseJob?.cancel()
        eph.update { it.copy(query = "", pickerOpen = false, pause = null, drawerOpen = false, focusSearch = false) }
    }

    override fun onChooseApps() { state.value?.space?.id?.let { navigate(Nav.EditSpace(it)) } }
    override fun onEditSpace(id: String) { eph.update { it.copy(pickerOpen = false) }; navigate(Nav.EditSpace(id)) }
    override fun onWebSearch(query: String) {
        event("search_used", "target" to "web")
        eph.update { it.copy(drawerOpen = false, focusSearch = false, query = "") }
        val browser = state.value?.space?.roleApps?.get(io.shah.spaceslauncher.model.Role.BROWSER)?.pkg
        if (!catalog.searchWeb(query, browser)) eph.update { it.copy(hint = "No app on this phone can search the web") }
    }

    override fun onDoubleTapHome() { if (state.value?.doubleTapLock == true) navigate(Nav.Lock) }
    override fun onAddPhotos() { state.value?.space?.id?.let { navigate(Nav.AddPhotos(it)) } }
    override fun onManagePhotos() { state.value?.space?.id?.let { navigate(Nav.EditPhotos(it)) } }
    override fun onOpenSettings() { eph.update { it.copy(pickerOpen = false) }; navigate(Nav.Settings) }
}
