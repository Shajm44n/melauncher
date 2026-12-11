package io.shah.spaceslauncher.ui

import io.shah.spaceslauncher.apps.InstalledApp
import io.shah.spaceslauncher.model.Space

data class PauseState(val app: InstalledApp, val secondsLeft: Int)

/** On leaving a quiet Space: how long, and which apps sent the most while it was on (top three). */
data class HeldSummary(val spaceName: String, val minutes: Int, val byApp: List<Pair<String, Int>> = emptyList())

data class HomeUiState(
    val space: Space,
    val spaces: List<Space>,
    /** One entry per pinned slot; null where the slot's app isn't installed. */
    val pinned: List<InstalledApp?>,
    /** Empty when the dock is turned off. Phone is always first. */
    val dock: List<InstalledApp?>,
    /** The Space's visible apps, sorted by label. */
    val allApps: List<InstalledApp>,
    /** The apps opened last (newest first, at most six) that this Space shows; the list leads with them. */
    val recent: List<InstalledApp> = emptyList(),
    val query: String = "",
    val results: List<InstalledApp> = emptyList(),
    val pause: PauseState? = null,
    val held: HeldSummary? = null,
    val pickerOpen: Boolean = false,
    /** The app list / search page (swipe up, or "all apps"). */
    val drawerOpen: Boolean = false,
    /** The list was opened by tapping the search bar, so its field takes the keyboard straight away. */
    val focusSearch: Boolean = false,
    val hint: String? = null,
    val showChooseApps: Boolean = false,
    val pauseApps: Set<io.shah.spaceslauncher.model.AppRef> = emptySet(),
    val threeFingerSwipe: Boolean = true,
    val swipeFingers: Int = 2,
    val doubleTapLock: Boolean = false,
    val liveBackgrounds: Boolean = true,
    /** When the next system alarm rings (epoch ms), if one is set. */
    val nextAlarmMs: Long? = null,
    /** The running Focus session, in a Space with a focus timer. */
    val focus: FocusState? = null,
    /** How many usage suggestions are waiting in Settings. */
    val suggestionCount: Int = 0,
    /** Up to three recent notifications for this Space's home (empty when off or not allowed). */
    val notes: List<io.shah.spaceslauncher.notify.Note> = emptyList(),
    /** Package → number of notifications, for badges on home. */
    val badges: Map<String, Int> = emptyMap(),
    /** After an automatic switch: what happened, with Undo. */
    val banner: String? = null,
)

/** A Focus session: how long, how much is left (never below 0), when it ends, and the Space to go back to. */
data class FocusState(val totalMs: Long, val leftMs: Long, val endsAtMs: Long, val backTo: String?)

interface HomeActions {
    fun onAppTap(app: InstalledApp)
    fun onPauseCancel()
    fun onPauseOpenNow()
    fun onQuery(q: String)
    fun onSelectSpace(id: String)
    fun onNextSpace()
    fun onPreviousSpace()
    fun onOpenPicker()
    fun onOpenDrawer()
    /** The search bar was tapped: the app list opens with the keyboard up. */
    fun onOpenSearch() = onOpenDrawer()
    /** The keyboard's Search key: open the app typed, or search the web for the words. */
    fun onSubmitSearch() {}
    fun onClosePicker()
    fun onDismissHeld()
    fun onDismissHint()
    fun onHome()
    fun onChooseApps()
    fun onEditSpace(id: String)
    fun onOpenSettings()
    fun onWebSearch(query: String)
    /** Leave a Focus session for the Space you came from (or the Home Space). */
    fun onEndFocus() {}
    /** Open what a notification in the feed opens. */
    fun onNoteTap(note: io.shah.spaceslauncher.notify.Note) {}
    /** Go back to where an automatic switch came from. */
    fun onUndoSwitch() {}
    fun onDismissBanner() {}
    /** A double-tap on empty home: lock the phone when that's turned on. */
    fun onDoubleTapHome() {}
    /** Choose photos of your people for this Space's home. */
    fun onAddPhotos() {}
    /** See, add to or change this Space's photos. */
    fun onManagePhotos() {}
}

/** Pinned apps to show on home: an app already in the dock is not repeated. */
val HomeUiState.homePinned: List<io.shah.spaceslauncher.apps.InstalledApp>
    get() {
        val inDock = dock.mapNotNullTo(mutableSetOf()) { it?.ref }
        return pinned.filterNotNull().filter { it.ref !in inDock }
    }
