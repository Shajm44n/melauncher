package io.shah.spaceslauncher.ui.editor

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import io.shah.spaceslauncher.model.showsWidgets
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.shah.spaceslauncher.apps.InstalledApp
import io.shah.spaceslauncher.model.QuietRule
import io.shah.spaceslauncher.model.SearchBar
import io.shah.spaceslauncher.model.Role
import io.shah.spaceslauncher.model.Slot
import io.shah.spaceslauncher.model.ThemeId
import io.shah.spaceslauncher.model.WallpaperSpec
import io.shah.spaceslauncher.model.access
import io.shah.spaceslauncher.ui.access.about
import io.shah.spaceslauncher.ui.access.label
import io.shah.spaceslauncher.ui.common.AppPickerDialog
import io.shah.spaceslauncher.ui.common.ChipRow
import io.shah.spaceslauncher.ui.common.Form
import io.shah.spaceslauncher.ui.common.FormCard
import io.shah.spaceslauncher.ui.common.FormPage
import io.shah.spaceslauncher.ui.common.FormRow
import io.shah.spaceslauncher.ui.common.SectionTitle
import io.shah.spaceslauncher.ui.common.SwitchRow
import io.shah.spaceslauncher.ui.theme.displayName

/** A role's name as people say it: VIDEO_CALL → "Video call". */
/** Roles a Space can open in its own app (main spec §5.2, "preferred app per role"). */
val PREFERRED_ROLES = listOf(Role.BROWSER, Role.MAIL, Role.MUSIC, Role.MAPS, Role.CAMERA)

val Role.label: String get() = name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }

private enum class Picking { PIN, HIDE, PAUSE, DOCK, ICON_APP }

/**
 * Basic settings are always visible; the rest sit under "More options".
 * [quietAccess] says whether Do Not Disturb access is granted; [onAllowQuiet] opens the system page.
 */
@Composable
fun SpaceEditorScreen(
    vm: SpaceEditorViewModel,
    apps: List<InstalledApp>,
    resolve: (Slot) -> InstalledApp?,
    quietAccess: Boolean,
    onAllowQuiet: () -> Unit,
    onPickPhoto: () -> Unit,
    onClose: () -> Unit,
    /** Opens the phone's ringtone picker; the result comes back through [SpaceEditorViewModel.setRingtone]. */
    onPickRingtone: () -> Unit = {},
    /** Installed packages of a pause group (like social apps), so the editor can list exactly what pauses. */
    pauseGroups: (io.shah.spaceslauncher.model.RoleGroup) -> Set<String> = { emptySet() },
    /** Messenger packages offered as one-tap additions to the pause list. */
    messengers: Set<String> = io.shah.spaceslauncher.apps.RoleResolver.MESSENGERS,
    ringtoneName: (String) -> String = { "Chosen ringtone" },
    /** Installed third-party icon packs (package to label). */
    iconPacks: List<io.shah.spaceslauncher.apps.IconPack> = emptyList(),
    /** Paired Bluetooth devices (address to name); null until "Nearby devices" is allowed. */
    bluetoothDevices: () -> List<Pair<String, String>>? = { emptyList() },
    onAllowBluetooth: () -> Unit = {},
    /** Precise location is allowed, so the Wi-Fi name can be read. */
    wifiAccess: Boolean = false,
    currentWifi: () -> String? = { null },
    onAllowWifi: () -> Unit = {},
    /** A schedule rule was turned on: the heads-up needs notification permission. */
    onScheduleOn: () -> Unit = {},
    is24Hour: Boolean = true,
    /** "Modify system settings" is allowed, so a chosen ringtone can be applied. */
    writeSettings: Boolean = true,
    onAllowWriteSettings: () -> Unit = {},
    /** Opens the photo picker for several photos; they come back through [SpaceEditorViewModel.addPhotos]. */
    onPickPhotos: () -> Unit = {},
    /** Opens the widget picker; the chosen widget comes back through [SpaceEditorViewModel.addWidget]. */
    onAddWidget: () -> Unit = {},
    /** A widget was taken off this Space: free its system id. */
    onWidgetRemoved: (Int) -> Unit = {},
    /** A widget's name from its provider. */
    widgetLabel: (String) -> String = { it.substringAfterLast('.') },
    /** Open scrolled to the photos (from home's photo button or Settings). */
    startAtPhotos: Boolean = false,
) {
    val space by vm.space.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val deleted by vm.deleted.collectAsStateWithLifecycle()
    LaunchedEffect(deleted) { if (deleted) onClose() }
    val s = space ?: return
    var more by rememberSaveable { mutableStateOf(false) }
    var picking by remember { mutableStateOf<Picking?>(null) }
    var iconFor by remember { mutableStateOf<InstalledApp?>(null) }
    var preferFor by remember { mutableStateOf<Role?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var choosingPack by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf<AddRule?>(null) }
    val rules by vm.rules.collectAsStateWithLifecycle()
    var name by rememberSaveable(s.id) { mutableStateOf(s.name) }
    fun slotLabel(slot: Slot) = resolve(slot)?.label ?: (slot as? Slot.ForRole)?.role?.label ?: "Not installed"
    fun appLabel(ref: io.shah.spaceslauncher.model.AppRef) = apps.firstOrNull { it.ref == ref }?.label ?: ref.pkg

    val list = androidx.compose.foundation.lazy.rememberLazyListState()
    // Photos sit right after the name, so item 1 is where they start.
    LaunchedEffect(startAtPhotos) { if (startAtPhotos && (s.theme == ThemeId.HEARTH || s.photos.isNotEmpty())) list.scrollToItem(1) }
    FormPage("Edit ${s.name}", onClose, list) {
        item {
            SectionTitle("Name")
            OutlinedTextField(
                name, { name = it }, Modifier.fillMaxWidth(), singleLine = true,
                isError = error == "Give this Space a name", supportingText = error?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { vm.rename(name) }),
            )
            LaunchedEffect(name) { if (name.isNotBlank() && name.trim() != s.name) vm.rename(name) }
        }
        if (s.theme == ThemeId.HEARTH || s.photos.isNotEmpty()) item {
            SectionTitle("Photos of your people")
            PhotoGrid(s.photos, onRemove = vm::removePhoto, onFirst = vm::photoFirst)
            FormCard {
                if (s.photos.size < SpaceEditorViewModel.MAX_PHOTOS) FormRow("Add photos", color = Form.Accent, onClick = onPickPhotos)
                if (s.theme == ThemeId.HEARTH && s.photos.isEmpty()) SwitchRow(
                    "Real photos for the time of day", s.timePhotos,
                    "Until you add your own: sunrise, a sunny meadow, golden evening, dusk, a moonlit night", vm::setTimePhotos,
                )
                FormRow(
                    if (s.photos.isEmpty()) "Up to ${SpaceEditorViewModel.MAX_PHOTOS} photos" else "${s.photos.size} of ${SpaceEditorViewModel.MAX_PHOTOS}",
                    "They drift slowly behind home. Tap one to put it first: it also goes on the lock screen.",
                )
            }
        }
        item {
            SectionTitle("Look")
            ChipRow(ThemeId.entries, s.theme, { it.displayName }, vm::setTheme)
            // Work's look sits on a real photo for the time of day (Hearth's switch is with its photos).
            if (s.theme == ThemeId.MONO) Box(Modifier.padding(top = 10.dp)) { FormCard {
                SwitchRow(
                    "Real photos for the time of day", s.timePhotos,
                    "Sunrise, a sunny meadow, golden evening, dusk, a moonlit night", vm::setTimePhotos,
                )
            } }
        }
        item {
            SectionTitle("Open apps as")
            ChipRow(io.shah.spaceslauncher.model.AppAccess.entries, s.access, { it.label }, vm::setAppAccess)
            Text(s.access.about, color = Form.Muted, modifier = Modifier.padding(top = 6.dp, start = 4.dp))
        }
        item {
            SectionTitle("Search")
            ChipRow(
                SearchBar.entries, s.search.bar,
                { when (it) { SearchBar.TOP -> "Bar at top"; SearchBar.BOTTOM -> "Bar at bottom"; SearchBar.HIDDEN -> "Swipe up only" } },
                vm::setSearchBar,
            )
            var hint by remember(s.id) { mutableStateOf(s.search.hint) }
            OutlinedTextField(
                hint, { hint = it.take(40) }, Modifier.fillMaxWidth().padding(top = 8.dp), singleLine = true,
                label = { Text("Words in the search bar") }, placeholder = { Text("Search") },
            )
            LaunchedEffect(hint) { if (hint.trim() != s.search.hint) vm.setSearchHint(hint) }
            FormCard { SwitchRow("Offer web search", s.search.web, "When you type, a row to search the web", vm::setWebSearch) }
        }
        item {
            SectionTitle("Wallpaper")
            FormCard {
                FormRow("Theme art", if (s.wallpaper == WallpaperSpec.ThemeArt) "In use" else null, onClick = { vm.setWallpaper(WallpaperSpec.ThemeArt) })
                FormRow("Choose a photo…", if (s.wallpaper is WallpaperSpec.Photo) "In use" else null, onClick = onPickPhoto)
            }
        }
        item {
            SectionTitle("Widgets")
            FormCard {
                if (!s.showsWidgets) {
                    FormRow("Not in this look", "Black text and Night keep home calm, so they show no widgets.")
                } else {
                    s.widgets.forEachIndexed { i, w ->
                        val label = widgetLabel(w.provider)
                        FormRow(label) {
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                TextButton(onClick = { vm.setWidgetHeight(w.id, io.shah.spaceslauncher.widgets.WidgetSizes.next(w.heightDp)) }) {
                                    Text(io.shah.spaceslauncher.widgets.WidgetSizes.name(w.heightDp))
                                }
                                if (i > 0) IconButton(onClick = { vm.moveWidgetUp(w.id) }) { Icon(Icons.Outlined.KeyboardArrowUp, "Move $label up", tint = Form.Muted) }
                                IconButton(onClick = { vm.removeWidget(w.id); onWidgetRemoved(w.id) }) { Icon(Icons.Outlined.Close, "Remove widget $label", tint = Form.Muted) }
                            }
                        }
                    }
                    if (s.widgets.size < SpaceEditorViewModel.MAX_WIDGETS) FormRow("Add a widget", "Clock, weather, calendar, notes…", color = Form.Accent, onClick = onAddWidget)
                }
            }
        }
        item {
            SectionTitle("Apps on the home screen")
            FormCard {
                s.pinned.forEachIndexed { i, slot ->
                    FormRow(slotLabel(slot)) {
                        Row {
                            if (i > 0) IconButton(onClick = { vm.movePinned(i, i - 1) }) { Icon(Icons.Outlined.KeyboardArrowUp, "Move up", tint = Form.Muted) }
                            IconButton(onClick = { vm.removePinned(i) }) { Icon(Icons.Outlined.Close, "Remove", tint = Form.Muted) }
                        }
                    }
                }
                if (s.pinned.size < SpaceEditorViewModel.MAX_PINNED) FormRow("Add an app", color = Form.Accent, onClick = { picking = Picking.PIN })
            }
        }
        item {
            // Everything that pauses, in one list: explicit apps plus installed apps of the Space's pause groups.
            val groupRefs = apps.filter { a -> s.pauseRoles.any { a.ref.pkg in pauseGroups(it) } }.map { it.ref }.toSet()
            val paused = apps.filter { it.ref in s.pauseApps || it.ref in groupRefs }
            SectionTitle("Pause before opening")
            FormCard {
                if (paused.isEmpty()) FormRow("Nothing pauses in this Space", "Paused apps wait a few seconds, so you can change your mind")
                paused.forEach { a -> FormRow(a.label) { IconButton(onClick = { vm.unpause(a.ref, groupRefs) }) { Icon(Icons.Outlined.Close, "No pause for ${a.label}", tint = Form.Muted) } } }
                apps.filter { it.ref.pkg in messengers && it !in paused }.forEach { a ->
                    FormRow("Pause ${a.label} too", color = Form.Accent, onClick = { vm.togglePause(a.ref) })
                }
                FormRow("Add an app to pause", color = Form.Accent, onClick = { picking = Picking.PAUSE })
                FormRow("Pause length", "${s.pauseSeconds} seconds")
                Slider(
                    s.pauseSeconds.toFloat(), { vm.setPauseSeconds(it.toInt()) }, valueRange = 1f..10f, steps = 8,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
        item {
            SectionTitle("Notifications")
            FormCard {
                SwitchRow("Quiet notifications", s.quiet.enabled, "Do Not Disturb while you're in this Space", vm::setQuiet)
                if (s.quiet.enabled && !quietAccess) {
                    FormRow("Needs Do Not Disturb access.", color = Form.Accent, onClick = onAllowQuiet) { TextButton(onClick = onAllowQuiet) { Text("Allow") } }
                }
                SwitchRow("Notifications on home", s.feed, "The latest three, when turned on in Settings", vm::setFeed)
            }
        }
        item {
            SectionTitle("Sound")
            ChipRow(
                io.shah.spaceslauncher.model.SoundMode.entries, s.sound.mode,
                { when (it) { io.shah.spaceslauncher.model.SoundMode.KEEP -> "As it is"; io.shah.spaceslauncher.model.SoundMode.RING -> "Ring"; io.shah.spaceslauncher.model.SoundMode.VIBRATE -> "Vibrate"; io.shah.spaceslauncher.model.SoundMode.SILENT -> "Silent" } },
                vm::setSoundMode,
            )
            FormCard {
                val mode = s.sound.mode
                if ((mode == io.shah.spaceslauncher.model.SoundMode.SILENT || mode == io.shah.spaceslauncher.model.SoundMode.VIBRATE) && !quietAccess) {
                    FormRow("Needs Do Not Disturb access to change the ringer.", color = Form.Accent, onClick = onAllowQuiet) { TextButton(onClick = onAllowQuiet) { Text("Allow") } }
                }
                FormRow("Ringtone", s.sound.ringtone?.let(ringtoneName) ?: "The phone's ringtone", onClick = onPickRingtone) {
                    if (s.sound.ringtone != null) IconButton(onClick = { vm.setRingtone(null) }) { Icon(Icons.Outlined.Close, "Use the phone's ringtone", tint = Form.Muted) }
                }
                if (s.sound.ringtone != null && !writeSettings) {
                    FormRow("Not applied · allow “Modify system settings”", color = Form.Accent, onClick = onAllowWriteSettings) { TextButton(onClick = onAllowWriteSettings) { Text("Allow") } }
                }
            }
        }
        item {
            SectionTitle("Switch automatically")
            FormCard {
                rules.forEach { r ->
                    val state = if (r.enabled) "On" else "Off"
                    val needs = when {
                        r.trigger is io.shah.spaceslauncher.model.Trigger.Wifi && !wifiAccess -> " · needs precise location"
                        r.trigger is io.shah.spaceslauncher.model.Trigger.Bluetooth && bluetoothDevices() == null -> " · needs Nearby devices"
                        else -> ""
                    }
                    FormRow(io.shah.spaceslauncher.ui.common.ruleTitle(r, is24Hour), state + needs, onClick = {
                        vm.setRuleEnabled(r.id, !r.enabled)
                        if (!r.enabled && r.trigger is io.shah.spaceslauncher.model.Trigger.Schedule) onScheduleOn()
                    }) {
                        androidx.compose.material3.Switch(r.enabled, onCheckedChange = null, colors = androidx.compose.material3.SwitchDefaults.colors(checkedTrackColor = Form.Accent, checkedThumbColor = Form.Bg))
                        IconButton(onClick = { vm.deleteRule(r.id) }) { Icon(Icons.Outlined.Close, "Delete rule", tint = Form.Muted) }
                    }
                }
                if (rules.isNotEmpty()) FormRow("When rules overlap, the higher one in Settings wins. Device and Wi-Fi rules start above schedules.", color = Form.Muted)
                FormRow("Add a schedule", color = Form.Accent, onClick = { adding = AddRule.SCHEDULE })
                FormRow("Add a Bluetooth device", "Like your car or earbuds", color = Form.Accent, onClick = { adding = AddRule.BLUETOOTH })
                FormRow("Add a Wi-Fi network", "Needs precise location", color = Form.Accent, onClick = { adding = AddRule.WIFI })
            }
        }
        item {
            FormRow(if (more) "Fewer options" else "More options", color = Form.Accent, onClick = { more = !more })
        }
        if (more) {
            item {
                SectionTitle("Hidden apps")
                FormCard {
                    s.hidden.forEach { ref -> FormRow(appLabel(ref), "Found only by typing its full name") { IconButton(onClick = { vm.toggleHidden(ref) }) { Icon(Icons.Outlined.Close, "Unhide", tint = Form.Muted) } } }
                    FormRow("Hide an app", color = Form.Accent, onClick = { picking = Picking.HIDE })
                }
            }
            item {
                SectionTitle("Who gets through when quiet")
                ChipRow(
                    QuietRule.Allow.entries, s.quiet.allow,
                    { when (it) { QuietRule.Allow.NONE -> "Only alarms"; QuietRule.Allow.STARRED -> "Starred contacts"; QuietRule.Allow.REPEAT_CALLERS -> "Repeat callers" } },
                    vm::setAllow,
                )
            }
            item {
                SectionTitle("Dock for this Space")
                FormCard {
                    SwitchRow("Use the usual dock", s.dockOverride == null) { usual ->
                        vm.setDockOverride(if (usual) null else listOf(Slot.ForRole(Role.PHONE)))
                    }
                    s.dockOverride?.let { dock ->
                        dock.forEachIndexed { i, slot ->
                            FormRow(slotLabel(slot), if (i == 0) "Always first" else null) {
                                if (i > 0) IconButton(onClick = { vm.setDockOverride(dock.filterIndexed { j, _ -> j != i }) }) { Icon(Icons.Outlined.Close, "Remove", tint = Form.Muted) }
                            }
                        }
                        if (dock.size < SpaceEditorViewModel.MAX_DOCK) FormRow("Add to dock", color = Form.Accent, onClick = { picking = Picking.DOCK })
                    }
                }
            }
            item {
                SectionTitle("Icons")
                FormCard {
                    val packName = s.iconPack?.let { p -> iconPacks.firstOrNull { it.pkg == p }?.label ?: "Pack not installed" } ?: "Theme icons"
                    FormRow("Icon pack", packName, onClick = { choosingPack = true })
                    s.iconOverrides.forEach { (pkg, role) ->
                        FormRow(apps.firstOrNull { it.ref.pkg == pkg }?.label ?: pkg, "Shown as ${runCatching { Role.valueOf(role).label }.getOrDefault(role)}") {
                            IconButton(onClick = { vm.setIconOverride(pkg, null) }) { Icon(Icons.Outlined.Close, "Reset", tint = Form.Muted) }
                        }
                    }
                    FormRow("Change an app's icon", "Line icons in Monochrome", color = Form.Accent, onClick = { picking = Picking.ICON_APP })
                }
            }
            item {
                SectionTitle("Preferred apps")
                FormCard {
                    PREFERRED_ROLES.forEach { role ->
                        val chosen = s.roleApps[role]
                        FormRow(role.label, chosen?.let(::appLabel) ?: "Usual app", onClick = { preferFor = role }) {
                            if (chosen != null) IconButton(onClick = { vm.setPreferredApp(role, null) }) { Icon(Icons.Outlined.Close, "Use the usual app", tint = Form.Muted) }
                        }
                    }
                }
            }
        }
        item {
            SectionTitle("")
            FormCard { FormRow("Delete this Space", color = Form.Danger, onClick = { confirmDelete = true }) }
            if (error == "Keep at least one Space") Text(error!!, color = Form.Danger, modifier = Modifier.padding(16.dp))
            androidx.compose.foundation.layout.Spacer(Modifier.padding(24.dp))
        }
    }

    picking?.let { p ->
        val title = when (p) { Picking.PIN -> "Add to home"; Picking.HIDE -> "Hide an app"; Picking.PAUSE -> "Pause before opening"; Picking.DOCK -> "Add to dock"; Picking.ICON_APP -> "Which app?" }
        AppPickerDialog(title, apps, onDismiss = { picking = null }) { app ->
            picking = null
            when (p) {
                Picking.PIN -> vm.addPinned(Slot.Fixed(app.ref))
                Picking.HIDE -> vm.toggleHidden(app.ref)
                Picking.PAUSE -> vm.togglePause(app.ref)
                Picking.DOCK -> vm.setDockOverride(s.dockOverride.orEmpty() + Slot.Fixed(app.ref))
                Picking.ICON_APP -> iconFor = app
            }
        }
    }
    preferFor?.let { role ->
        AppPickerDialog("${role.label} in ${s.name}", apps, onDismiss = { preferFor = null }) { app ->
            preferFor = null
            vm.setPreferredApp(role, app.ref)
        }
    }
    iconFor?.let { app ->
        AlertDialog(
            onDismissRequest = { iconFor = null },
            title = { Text("Icon for ${app.label}") },
            text = { ChipRow(Role.entries, null, { it.label }) { role -> vm.setIconOverride(app.ref.pkg, role); iconFor = null } },
            confirmButton = { TextButton(onClick = { iconFor = null }) { Text("Cancel") } },
        )
    }
    when (adding) {
        AddRule.SCHEDULE -> ScheduleDialog(is24Hour, onDismiss = { adding = null }) { days, start, end ->
            adding = null; vm.addSchedule(days, start, end); onScheduleOn()
        }
        AddRule.BLUETOOTH -> {
            val devices = bluetoothDevices()
            AlertDialog(
                onDismissRequest = { adding = null },
                title = { Text("Switch to ${s.name} when…") },
                text = {
                    androidx.compose.foundation.layout.Column {
                        when {
                            devices == null -> FormRow("Allow Nearby devices", "To see your paired devices", color = Form.Accent, onClick = onAllowBluetooth)
                            devices.isEmpty() -> Text("No paired devices. Pair one in the phone's Bluetooth settings first.", color = Form.Muted)
                            else -> devices.forEach { (address, name) -> FormRow(name, onClick = { adding = null; vm.addBluetooth(address, name) }) }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { adding = null }) { Text("Cancel") } },
            )
        }
        AddRule.WIFI -> {
            var ssid by remember { mutableStateOf(currentWifi().orEmpty()) }
            AlertDialog(
                onDismissRequest = { adding = null },
                title = { Text("Switch to ${s.name} on Wi-Fi") },
                text = { WifiFields(ssid, { ssid = it }, wifiAccess, currentWifi, onAllowWifi) },
                confirmButton = { TextButton(onClick = { adding = null; vm.addWifi(ssid) }, enabled = ssid.isNotBlank()) { Text("Add") } },
                dismissButton = { TextButton(onClick = { adding = null }) { Text("Cancel") } },
            )
        }
        null -> {}
    }
    if (choosingPack) {
        AlertDialog(
            onDismissRequest = { choosingPack = false },
            title = { Text("Icon pack for ${s.name}") },
            text = {
                androidx.compose.foundation.layout.Column {
                    FormRow("Theme icons", "Drawn for this Space's view", onClick = { vm.setIconPack(null); choosingPack = false })
                    iconPacks.forEach { pack -> FormRow(pack.label, onClick = { vm.setIconPack(pack.pkg); choosingPack = false }) }
                    if (iconPacks.isEmpty()) Text("No icon packs installed. Packs made for Nova or ADW work here.", color = Form.Muted, modifier = Modifier.padding(top = 8.dp))
                }
            },
            confirmButton = { TextButton(onClick = { choosingPack = false }) { Text("Cancel") } },
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete ${s.name}?") },
            text = { Text("Its apps stay on your phone. Only this Space goes.") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; vm.delete() }) { Text("Delete", color = Form.Danger) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Keep") } },
        )
    }
}

private enum class AddRule { SCHEDULE, BLUETOOTH, WIFI }

/** Days (Monday first) and start and end times, with the phone's own time picker. */
@Composable
private fun ScheduleDialog(is24: Boolean, onDismiss: () -> Unit, onAdd: (Set<Int>, Int, Int) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var days by remember { mutableStateOf(setOf(1, 2, 3, 4, 5)) }
    var start by remember { mutableStateOf(9 * 60) }
    var end by remember { mutableStateOf(17 * 60) }
    fun pick(minute: Int, set: (Int) -> Unit) =
        android.app.TimePickerDialog(context, { _, h, m -> set(h * 60 + m) }, minute / 60, minute % 60, is24).show()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add a schedule") },
        text = {
            androidx.compose.foundation.layout.Column {
                Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)) {
                    listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { i, letter ->
                        val day = i + 1
                        val on = day in days
                        Text(
                            letter, color = if (on) Form.Bg else Form.Ink,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.size(34.dp).clip(androidx.compose.foundation.shape.CircleShape)
                                .background(if (on) Form.Accent else Form.Card)
                                .clickable(role = androidx.compose.ui.semantics.Role.Checkbox) { days = if (on) days - day else days + day }
                                .padding(top = 7.dp)
                                .semantics { contentDescription = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")[i] },
                        )
                    }
                }
                FormRow("Starts", io.shah.spaceslauncher.ui.common.timeText(start, is24), onClick = { pick(start) { start = it } })
                FormRow("Ends", io.shah.spaceslauncher.ui.common.timeText(end, is24) + if (end <= start) " (next day)" else "", onClick = { pick(end) { end = it } })
            }
        },
        confirmButton = { TextButton(onClick = { onAdd(days, start, end) }, enabled = days.isNotEmpty()) { Text("Add") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** The Wi-Fi rule dialog's body. Once precise location is allowed, it fills in the phone's network unless a name was typed. */
@Composable
internal fun WifiFields(ssid: String, onSsid: (String) -> Unit, wifiAccess: Boolean, currentWifi: () -> String?, onAllowWifi: () -> Unit) {
    LaunchedEffect(wifiAccess) { if (ssid.isBlank()) currentWifi()?.let(onSsid) }
    androidx.compose.foundation.layout.Column {
        if (!wifiAccess) {
            Text("Android shows a Wi-Fi network's name only to apps with precise location. Spaces uses it for this and nothing else. Choose “Precise”, not “Approximate”, when Android asks.", color = Form.Muted)
            FormRow("Allow precise location", color = Form.Accent, onClick = onAllowWifi)
        }
        OutlinedTextField(ssid, onSsid, label = { Text("Network name") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
    }
}

/** Three photos to a row; the first is marked, each has a remove button. */
@Composable
private fun PhotoGrid(photos: List<String>, onRemove: (String) -> Unit, onFirst: (String) -> Unit) {
    if (photos.isEmpty()) return
    val loader = io.shah.spaceslauncher.ui.common.LocalPhotoLoader.current
    Column(Modifier.padding(bottom = 10.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
        photos.chunked(3).forEachIndexed { r, row ->
            Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                row.forEachIndexed { c, name ->
                    val i = r * 3 + c
                    val img by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, name, loader) { value = loader?.load(name, thumb = true) }
                    androidx.compose.foundation.layout.Box(
                        Modifier.weight(1f).aspectRatio(1f).clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                            .background(Form.Muted.copy(alpha = 0.2f))
                            .clickable(onClickLabel = "Put photo ${i + 1} first") { onFirst(name) },
                    ) {
                        img?.let {
                            androidx.compose.foundation.Image(it, null, Modifier.matchParentSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                        }
                        if (i == 0) Text(
                            "Lock screen", color = androidx.compose.ui.graphics.Color.White, fontSize = 11.sp,
                            modifier = Modifier.align(androidx.compose.ui.Alignment.BottomStart).padding(6.dp)
                                .background(androidx.compose.ui.graphics.Color(0x99000000), androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                        IconButton(onClick = { onRemove(name) }, modifier = Modifier.align(androidx.compose.ui.Alignment.TopEnd)) {
                            androidx.compose.foundation.layout.Box(
                                Modifier.size(28.dp).background(androidx.compose.ui.graphics.Color(0x99000000), androidx.compose.foundation.shape.CircleShape),
                                contentAlignment = androidx.compose.ui.Alignment.Center,
                            ) { Icon(Icons.Outlined.Close, "Remove photo ${i + 1}", tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(16.dp)) }
                        }
                    }
                }
                repeat(3 - row.size) { androidx.compose.foundation.layout.Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
