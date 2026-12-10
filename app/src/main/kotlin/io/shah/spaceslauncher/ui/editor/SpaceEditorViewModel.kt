package io.shah.spaceslauncher.ui.editor

import io.shah.spaceslauncher.model.SearchBar
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.shah.spaceslauncher.data.ConfigRepository
import io.shah.spaceslauncher.model.AppRef
import io.shah.spaceslauncher.model.QuietRule
import io.shah.spaceslauncher.model.Role
import io.shah.spaceslauncher.model.Slot
import io.shah.spaceslauncher.model.Space
import io.shah.spaceslauncher.model.ThemeId
import io.shah.spaceslauncher.model.WallpaperSpec
import io.shah.spaceslauncher.model.plusWidget
import io.shah.spaceslauncher.switching.LastSpaceException
import io.shah.spaceslauncher.switching.SpaceSwitcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Edits one Space. Every change is saved at once; there is no Save button. */
class SpaceEditorViewModel(
    private val store: ConfigRepository,
    private val spaceId: String,
    private val onChanged: suspend () -> Unit = {},
) : ViewModel() {
    companion object {
        const val MAX_PINNED = 8
        const val MAX_DOCK = 4
        const val MAX_PHOTOS = 12
        const val MAX_WIDGETS = io.shah.spaceslauncher.model.MAX_WIDGETS
    }

    val space: StateFlow<Space?> = store.config.map { c -> c?.spaces?.firstOrNull { it.id == spaceId } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    /** True once this Space was deleted, so the screen closes. */
    private val _deleted = MutableStateFlow(false)
    val deleted: StateFlow<Boolean> = _deleted

    fun clearError() { _error.value = null }
    fun photoFailed() { _error.value = "Couldn't use that photo" }

    /** [reapply]: the change affects wallpaper or Do Not Disturb, so effects run again. */
    private fun edit(reapply: Boolean = false, change: (Space) -> Space) {
        viewModelScope.launch {
            store.update { c -> c.copy(spaces = c.spaces.map { if (it.id == spaceId) change(it) else it }) }
            if (reapply) onChanged()
        }
    }

    fun rename(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) { _error.value = "Give this Space a name"; return }
        _error.value = null
        edit { it.copy(name = clean.take(30)) }
    }

    fun setTheme(theme: ThemeId) = edit(reapply = true) { it.copy(theme = theme) }
    fun setWallpaper(spec: WallpaperSpec) = edit(reapply = true) { it.copy(wallpaper = spec) }

    /** Adds photos after the ones there, up to [MAX_PHOTOS] in all. */
    fun addPhotos(names: List<String>) = edit(reapply = true) { s -> s.copy(photos = (s.photos + names.filter { it !in s.photos }).take(MAX_PHOTOS)) }
    fun setTimePhotos(on: Boolean) = edit(reapply = true) { it.copy(timePhotos = on) }
    fun setDrawnSky(on: Boolean) = edit(reapply = true) { it.copy(drawnSky = on) }
    fun removePhoto(name: String) = edit(reapply = true) { s -> s.copy(photos = s.photos - name) }
    /** The first photo also goes on the lock screen. */
    fun photoFirst(name: String) = edit(reapply = true) { s -> if (name in s.photos) s.copy(photos = listOf(name) + (s.photos - name)) else s }

    /** Adds a widget at the bottom. Returns its id when it doesn't fit (the caller frees it), else null. */
    fun addWidget(ref: io.shah.spaceslauncher.model.WidgetRef): Int? {
        val now = space.value ?: return ref.id
        if (now.plusWidget(ref) == null) { _error.value = "Up to $MAX_WIDGETS widgets"; return ref.id }
        edit { s -> s.plusWidget(ref) ?: s }
        return null
    }
    fun removeWidget(id: Int) = edit { s -> s.copy(widgets = s.widgets.filter { it.id != id }) }
    fun setWidgetHeight(id: Int, heightDp: Int) = edit { s -> s.copy(widgets = s.widgets.map { if (it.id == id) it.copy(heightDp = heightDp) else it }) }
    fun moveWidgetUp(id: Int) = edit { s ->
        val i = s.widgets.indexOfFirst { it.id == id }
        if (i <= 0) s else s.copy(widgets = s.widgets.toMutableList().apply { add(i - 1, removeAt(i)) })
    }

    fun addPinned(slot: Slot) {
        val now = space.value ?: return
        if (slot in now.pinned) return
        if (now.pinned.size >= MAX_PINNED) { _error.value = "Up to $MAX_PINNED apps"; return }
        edit { it.copy(pinned = it.pinned + slot) }
    }

    fun movePinned(from: Int, to: Int) = edit { s ->
        if (from !in s.pinned.indices || to !in s.pinned.indices) s
        else s.copy(pinned = s.pinned.toMutableList().apply { add(to, removeAt(from)) })
    }

    fun removePinned(index: Int) = edit { s -> if (index in s.pinned.indices) s.copy(pinned = s.pinned.filterIndexed { i, _ -> i != index }) else s }

    fun toggleHidden(ref: AppRef) = edit { it.copy(hidden = it.hidden.toggle(ref)) }
    fun togglePause(ref: AppRef) = edit { it.copy(pauseApps = it.pauseApps.toggle(ref)) }
    /** Stop pausing [ref]. If it pauses as part of a group ([fromGroups]: that group's installed apps), the group
     *  becomes explicit apps first, so only [ref] stops pausing. */
    fun unpause(ref: AppRef, fromGroups: Set<AppRef>) = edit { s ->
        if (ref in s.pauseApps) s.copy(pauseApps = s.pauseApps - ref)
        else s.copy(pauseApps = s.pauseApps + fromGroups - ref, pauseRoles = emptySet())
    }
    fun setSearchBar(bar: SearchBar) = edit { it.copy(search = it.search.copy(bar = bar)) }
    fun setSearchHint(hint: String) = edit { it.copy(search = it.search.copy(hint = hint.trim().take(40))) }
    fun setWebSearch(on: Boolean) = edit { it.copy(search = it.search.copy(web = on)) }
    /** This Space's app for [role]; null goes back to the phone's usual app. */
    fun setPreferredApp(role: io.shah.spaceslauncher.model.Role, app: io.shah.spaceslauncher.model.AppRef?) = edit(reapply = true) {
        it.copy(roleApps = if (app == null) it.roleApps - role else it.roleApps + (role to app))
    }

    fun setFeed(on: Boolean) = edit { it.copy(feed = on) }
    fun setIconPack(pkg: String?) = edit { it.copy(iconPack = pkg) }
    fun setAppAccess(a: io.shah.spaceslauncher.model.AppAccess) = edit { it.copy(appAccess = a) }

    /** This Space's switching rules, in priority order. */
    val rules: StateFlow<List<io.shah.spaceslauncher.model.Rule>> = store.config.map { c -> c?.rules.orEmpty().filter { it.spaceId == spaceId } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private fun rulesChange(transform: (List<io.shah.spaceslauncher.model.Rule>) -> List<io.shah.spaceslauncher.model.Rule>) {
        viewModelScope.launch { store.update { c -> c.copy(rules = transform(c.rules)) } }
    }

    /** New rules go last (lowest priority) and start on. */
    /** New schedules go last; a device or Wi-Fi rule goes above the first schedule, since it's the more specific one. */
    private fun addRule(trigger: io.shah.spaceslauncher.model.Trigger) = rulesChange { rs ->
        val rule = io.shah.spaceslauncher.model.Rule("$spaceId-${java.util.UUID.randomUUID().toString().take(8)}", spaceId, trigger, enabled = true)
        val firstSchedule = rs.indexOfFirst { it.trigger is io.shah.spaceslauncher.model.Trigger.Schedule }
        if (trigger is io.shah.spaceslauncher.model.Trigger.Schedule || firstSchedule < 0) rs + rule
        else rs.toMutableList().apply { add(firstSchedule, rule) }
    }

    fun addSchedule(days: Set<Int>, startMinute: Int, endMinute: Int) {
        val clean = days.filterTo(mutableSetOf()) { it in 1..7 }
        if (clean.isEmpty()) return
        addRule(io.shah.spaceslauncher.model.Trigger.Schedule(clean, startMinute.coerceIn(0, 1439), endMinute.coerceIn(0, 1439)))
    }

    fun addBluetooth(address: String, name: String) = addRule(io.shah.spaceslauncher.model.Trigger.Bluetooth(address, name.ifBlank { address }))

    fun addWifi(ssid: String) { ssid.trim().takeIf { it.isNotEmpty() }?.let { addRule(io.shah.spaceslauncher.model.Trigger.Wifi(it)) } }

    fun setRuleEnabled(id: String, on: Boolean) = rulesChange { rs -> rs.map { if (it.id == id && it.spaceId == spaceId) it.copy(enabled = on) else it } }

    fun deleteRule(id: String) = rulesChange { rs -> rs.filterNot { it.id == id && it.spaceId == spaceId } }
    fun setSoundMode(mode: io.shah.spaceslauncher.model.SoundMode) = edit(reapply = true) { it.copy(sound = it.sound.copy(mode = mode)) }
    fun setRingtone(uri: String?) = edit(reapply = true) { it.copy(sound = it.sound.copy(ringtone = uri)) }

    fun setPauseSeconds(n: Int) = edit { it.copy(pauseSeconds = n.coerceIn(1, 10)) }
    fun setQuiet(enabled: Boolean) = edit(reapply = true) { it.copy(quiet = it.quiet.copy(enabled = enabled)) }
    fun setAllow(allow: QuietRule.Allow) = edit(reapply = true) { it.copy(quiet = it.quiet.copy(allow = allow)) }

    /** Null uses the shared dock. Phone always stays first; at most four. */
    fun setDockOverride(slots: List<Slot>?) = edit { s ->
        val phone = Slot.ForRole(Role.PHONE)
        s.copy(dockOverride = slots?.let { (listOf(phone) + it.filter { x -> x != phone }).distinct().take(MAX_DOCK) })
    }

    fun setIconOverride(pkg: String, role: Role?) = edit { s ->
        s.copy(iconOverrides = if (role == null) s.iconOverrides - pkg else s.iconOverrides + (pkg to role.name))
    }

    fun delete() {
        viewModelScope.launch {
            var failed = false
            store.update { c ->
                try { SpaceSwitcher.delete(c, spaceId) } catch (_: LastSpaceException) { failed = true; c }
            }
            if (failed) _error.value = "Keep at least one Space" else { onChanged(); _deleted.value = true }
        }
    }

    private fun <T> Set<T>.toggle(x: T) = if (x in this) this - x else this + x
}
