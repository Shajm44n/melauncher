package io.shah.spaceslauncher.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.shah.spaceslauncher.data.Backup
import io.shah.spaceslauncher.data.ConfigRepository
import io.shah.spaceslauncher.learn.Suggestions
import io.shah.spaceslauncher.model.AppRef
import io.shah.spaceslauncher.model.LauncherConfig
import io.shah.spaceslauncher.model.Presets
import io.shah.spaceslauncher.model.Suggestion
import io.shah.spaceslauncher.model.UsageLearner
import io.shah.spaceslauncher.model.Slot
import io.shah.spaceslauncher.model.Space
import io.shah.spaceslauncher.switching.LastSpaceException
import io.shah.spaceslauncher.switching.SpaceSwitcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID

/** Settings for the whole launcher: dock, gestures, home Space, Spaces list, backup. */
class SettingsViewModel(
    private val store: ConfigRepository,
    private val photosDir: File,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val onChanged: suspend () -> Unit = {},
    /** What the usage learner suggests; null where it isn't wired (previews). */
    val suggestions: Suggestions? = null,
    /** The app a slot stands for, so a role slot can be unpinned by app. */
    private val resolveRef: (Slot) -> AppRef? = { (it as? Slot.Fixed)?.app },
) : ViewModel() {
    val config: StateFlow<LauncherConfig?> = store.config.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Looks again at app use (at most every few hours unless [force]). */
    fun refreshTips(force: Boolean = false) {
        val tips = suggestions ?: return
        viewModelScope.launch { store.config.first()?.let { tips.refresh(it, force) } }
    }

    fun applyTip(tip: Suggestion) {
        suggestions?.drop(tip.id)
        change { UsageLearner.apply(it, tip, resolveRef) }
    }

    fun dismissTip(tip: Suggestion) {
        suggestions?.drop(tip.id)
        change { UsageLearner.dismiss(it, tip) }
    }

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message
    fun clearMessage() { _message.value = null }

    private fun change(transform: (LauncherConfig) -> LauncherConfig) { viewModelScope.launch { store.update(transform) } }

    /** Slot 1 is always Phone; slots 2–3 are Messages and Camera; slot 4 is the user's choice. */
    fun setDockSlot4(slot: Slot?) = change { c ->
        val first3 = c.dock.take(3)
        c.copy(dock = if (slot == null) first3 else first3 + slot)
    }

    fun setDockEnabled(on: Boolean) = change { it.copy(dockEnabled = on) }
    fun setSwipeFingers(n: Int) = change { it.copy(swipeFingers = n.coerceIn(2, 3)) }
    fun setThreeFingerSwipe(on: Boolean) = change { it.copy(threeFingerSwipe = on) }
    fun setNotesOnHome(on: Boolean) = change { it.copy(notesOnHome = on) }

    /** Rules higher in the list win when several hold. */
    fun moveRule(id: String, up: Boolean) = change { c ->
        val i = c.rules.indexOfFirst { it.id == id }
        val j = if (up) i - 1 else i + 1
        if (i < 0 || j !in c.rules.indices) c
        else c.copy(rules = c.rules.toMutableList().also { java.util.Collections.swap(it, i, j) })
    }

    fun setRuleEnabled(id: String, on: Boolean) = change { c -> c.copy(rules = c.rules.map { if (it.id == id) it.copy(enabled = on) else it }) }

    fun setDoubleTapLock(on: Boolean) = change { it.copy(doubleTapLock = on) }
    fun setLiveBackgrounds(on: Boolean) = change { it.copy(liveBackgrounds = on) }

    fun setHeadsUp(minutes: Int) = change { it.copy(headsUpMinutes = minutes.coerceIn(0, 60)) }
    fun setHomeSpace(id: String) = change { c -> if (c.spaces.any { it.id == id }) c.copy(homeSpaceId = id) else c }

    /** Adds a Space from the gallery; null if it's already there. Returns its id. */
    fun addFromGallery(id: String): String? {
        val preset = Presets.optional().firstOrNull { it.id == id } ?: return null
        if (config.value?.spaces?.any { it.id == id } == true) return null
        change { c -> if (c.spaces.any { it.id == id }) c else c.copy(spaces = c.spaces + preset) }
        return id
    }

    /** Adds a blank Space, or a copy of [duplicateOf]. Returns the new id. */
    fun addSpace(duplicateOf: String?): String {
        val id = "s-" + UUID.randomUUID().toString().take(8)
        change { c ->
            val source = c.spaces.firstOrNull { it.id == duplicateOf }
            val space = source?.copy(id = id, name = "${source.name} copy".take(30))
                ?: Space(id = id, name = "New Space", theme = SpaceSwitcher.current(c).theme)
            c.copy(spaces = c.spaces + space)
        }
        return id
    }

    fun deleteSpace(id: String) {
        viewModelScope.launch {
            var failed = false
            store.update { c -> try { SpaceSwitcher.delete(c, id) } catch (_: LastSpaceException) { failed = true; c } }
            if (failed) _message.value = "Keep at least one Space" else onChanged()
        }
    }

    /** Writes the backup and closes [out]. */
    fun export(open: () -> OutputStream?) {
        viewModelScope.launch {
            val c = store.config.first() ?: return@launch
            // Zip and file work, and opening the (maybe network-backed) document, stay off the main thread.
            _message.value = withContext(io) {
                runCatching { (open() ?: error("no file")).use { Backup.export(c, photosDir, it) } }
            }.fold({ "Backup saved" }, { "Couldn't save the backup" })
        }
    }

    /** Reads a backup and closes [input]. Any problem leaves the current setup as it is. */
    fun import(open: () -> InputStream?) {
        viewModelScope.launch {
            val result = withContext(io) {
                runCatching { open() ?: error("Couldn't open that file") }.fold({ s -> s.use { Backup.import(it, photosDir) } }, { Result.failure(it) })
            }
            result.fold(
                { c -> store.replace(c); onChanged(); _message.value = "Backup restored" },
                { e -> _message.value = e.message ?: "Couldn't read that backup" },
            )
        }
    }
}
