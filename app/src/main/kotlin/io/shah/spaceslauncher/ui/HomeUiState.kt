package io.shah.spaceslauncher.ui

import io.shah.spaceslauncher.apps.InstalledApp
import io.shah.spaceslauncher.model.Space

data class PauseState(val app: InstalledApp, val secondsLeft: Int)

data class HeldSummary(val spaceName: String, val minutes: Int)

data class HomeUiState(
    val space: Space,
    val spaces: List<Space>,
    /** One entry per pinned slot; null where the slot's app isn't installed. */
    val pinned: List<InstalledApp?>,
    /** Empty when the dock is turned off. Phone is always first. */
    val dock: List<InstalledApp?>,
    /** The Space's visible apps, sorted by label. */
    val allApps: List<InstalledApp>,
    val query: String = "",
    val results: List<InstalledApp> = emptyList(),
    val pause: PauseState? = null,
    val held: HeldSummary? = null,
    val pickerOpen: Boolean = false,
    val hint: String? = null,
    val showChooseApps: Boolean = false,
    val pauseApps: Set<io.shah.spaceslauncher.model.AppRef> = emptySet(),
    val threeFingerSwipe: Boolean = true,
)

interface HomeActions {
    fun onAppTap(app: InstalledApp)
    fun onPauseCancel()
    fun onPauseOpenNow()
    fun onQuery(q: String)
    fun onSelectSpace(id: String)
    fun onNextSpace()
    fun onPreviousSpace()
    fun onOpenPicker()
    fun onClosePicker()
    fun onDismissHeld()
    fun onDismissHint()
    fun onHome()
    fun onChooseApps()
    fun onEditSpace(id: String)
    fun onOpenSettings()
}
