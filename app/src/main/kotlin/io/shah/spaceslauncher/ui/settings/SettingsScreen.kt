package io.shah.spaceslauncher.ui.settings

import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.foundation.layout.Column
import io.shah.spaceslauncher.model.Presets
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.shah.spaceslauncher.apps.InstalledApp
import io.shah.spaceslauncher.model.Slot
import io.shah.spaceslauncher.ui.common.AppPickerDialog
import io.shah.spaceslauncher.ui.common.ChipRow
import io.shah.spaceslauncher.ui.common.Form
import io.shah.spaceslauncher.ui.common.FormCard
import io.shah.spaceslauncher.ui.common.FormPage
import io.shah.spaceslauncher.ui.common.FormRow
import io.shah.spaceslauncher.ui.common.SectionTitle
import io.shah.spaceslauncher.ui.common.SwitchRow
import io.shah.spaceslauncher.ui.editor.label

@Composable
fun SettingsScreen(
    vm: SettingsViewModel,
    apps: List<InstalledApp>,
    resolve: (Slot) -> InstalledApp?,
    quietAccess: Boolean,
    onAllowQuiet: () -> Unit,
    onEditSpace: (String) -> Unit,
    /** Opens a Space's editor at its photos. */
    onEditPhotos: (String) -> Unit = onEditSpace,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onClose: () -> Unit,
    onAllowUsage: () -> Unit = {},
    notesAccess: Boolean = false,
    onAllowNotes: () -> Unit = {},
    is24Hour: Boolean = true,
    /** "Skipped today" / "Starts at 9:15 today" for a rule held back from the heads-up. */
    ruleNote: (io.shah.spaceslauncher.model.Rule) -> String? = { null },
    /** The lock service is on in Accessibility settings. */
    lockAccess: Boolean = false,
    onAllowLock: () -> Unit = {},
    sharing: Sharing? = null,
    /** False in the direct-install build, which leaves out the Accessibility and notification services. */
    sensitiveServices: Boolean = true,
) {
    val config by vm.config.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val c = config ?: return
    var pickSlot4 by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<String?>(null) }
    var confirmImport by remember { mutableStateOf(false) }
    var lockDisclosure by remember { mutableStateOf(false) }
    var gallery by remember { mutableStateOf(false) }
    fun slotLabel(slot: Slot) = resolve(slot)?.label ?: (slot as? Slot.ForRole)?.role?.label ?: "Not installed"

    val tips = vm.suggestions?.state?.collectAsStateWithLifecycle()?.value
    androidx.compose.runtime.LaunchedEffect(Unit) { vm.refreshTips() }

    FormPage("Settings", onClose) {
        if (tips != null) item {
            SectionTitle("Suggestions")
            FormCard {
                when {
                    !tips.access -> FormRow("Allow usage access", "Spaces learns which apps you use in each Space and suggests changes. Nothing leaves your phone.", color = Form.Accent, onClick = onAllowUsage)
                    tips.list.isEmpty() -> FormRow("Nothing to change right now", "Spaces looks at the last week of app use in each Space")
                    else -> tips.list.forEach { tip ->
                        FormRow(tip.title, tip.detail) {
                            Row {
                                TextButton(onClick = { vm.dismissTip(tip) }) { Text("Not now", color = Form.Muted) }
                                TextButton(onClick = { vm.applyTip(tip) }) { Text("Apply", color = Form.Accent) }
                            }
                        }
                    }
                }
            }
        }
        item {
            SectionTitle("Spaces")
            FormCard {
                c.spaces.forEach { space ->
                    FormRow(space.name, if (space.id == c.homeSpaceId) "Home Space" else null, onClick = { onEditSpace(space.id) }) {
                        TextButton(onClick = { deleting = space.id }) { Text("Delete", color = Form.Muted) }
                    }
                }
                FormRow("Add a Space", color = Form.Accent, onClick = { gallery = true })
                FormRow("Copy ${c.spaces.firstOrNull { it.id == c.currentId }?.name ?: "this Space"}", color = Form.Accent, onClick = { onEditSpace(vm.addSpace(c.currentId)) })
            }
            message?.let { Text(it, color = Form.Accent, modifier = Modifier.padding(16.dp)) }
        }
        item {
            SectionTitle("Home Space")
            ChipRow(c.spaces.map { it.id }, c.homeSpaceId, { id -> c.spaces.first { it.id == id }.name }, vm::setHomeSpace)
        }
        item {
            SectionTitle("Dock")
            FormCard {
                SwitchRow("Show the dock", c.dockEnabled, onChange = vm::setDockEnabled)
                c.dock.take(3).forEachIndexed { i, slot -> FormRow(slotLabel(slot), if (i == 0) "Always first" else null) }
                FormRow(c.dock.getOrNull(3)?.let(::slotLabel) ?: "Empty", "Your choice — tap to change", onClick = { pickSlot4 = true })
            }
        }
        item {
            SectionTitle("Automatic switching")
            FormCard {
                if (c.rules.isEmpty()) FormRow("No rules yet", "Add them in a Space: Switch automatically")
                c.rules.forEachIndexed { i, r ->
                    val space = c.spaces.firstOrNull { it.id == r.spaceId }?.name ?: return@forEachIndexed
                    val note = if (r.enabled) ruleNote(r) else null
                    FormRow("$space · ${io.shah.spaceslauncher.ui.common.ruleTitle(r, is24Hour)}", note ?: if (r.enabled) "On" else "Off", onClick = { vm.setRuleEnabled(r.id, !r.enabled) }) {
                        if (i > 0) androidx.compose.material3.IconButton(onClick = { vm.moveRule(r.id, up = true) }) {
                            androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Outlined.KeyboardArrowUp, "Higher priority", tint = Form.Muted)
                        }
                        if (i < c.rules.lastIndex) androidx.compose.material3.IconButton(onClick = { vm.moveRule(r.id, up = false) }) {
                            androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Outlined.KeyboardArrowDown, "Lower priority", tint = Form.Muted)
                        }
                        androidx.compose.material3.Switch(r.enabled, onCheckedChange = { vm.setRuleEnabled(r.id, it) }, colors = androidx.compose.material3.SwitchDefaults.colors(checkedTrackColor = Form.Accent, checkedThumbColor = Form.Bg))
                    }
                }
                if (c.rules.size > 1) FormRow("Higher in the list wins when rules overlap", color = Form.Muted)
            }
            SectionTitle("Heads-up before a scheduled switch")
            io.shah.spaceslauncher.ui.common.ChipRow(listOf(0, 5, 10, 15), c.headsUpMinutes, { if (it == 0) "Off" else "$it min" }, vm::setHeadsUp)
        }
        item {
            SectionTitle("Look")
            FormCard {
                SwitchRow("Moving backgrounds", c.liveBackgrounds, "Backgrounds drift slowly and follow the tilt of your phone. Only while home is on screen.", onChange = vm::setLiveBackgrounds)
                c.spaces.filter { it.theme == io.shah.spaceslauncher.model.ThemeId.HEARTH || it.photos.isNotEmpty() }.forEach { sp ->
                    FormRow(
                        "Photos for ${sp.name}",
                        when (sp.photos.size) { 0 -> "None yet: showing photos for the time of day"; 1 -> "1 photo"; else -> "${sp.photos.size} photos" },
                        onClick = { onEditPhotos(sp.id) },
                    )
                }
            }
        }
        item {
            SectionTitle("Gestures")
            FormCard {
                SwitchRow("Swipe with several fingers to change Space", c.threeFingerSwipe, onChange = vm::setThreeFingerSwipe)
                if (c.threeFingerSwipe) FormRow("Fingers for the swipe", "Two is easier with one hand; three avoids accidental swipes.") {
                    ChipRow(listOf(2, 3), c.swipeFingers, { "$it fingers" }, vm::setSwipeFingers)
                }
                if (!sensitiveServices) FormRow("Double-tap to lock and notifications on home", "In the Play Store version. Android blocks them in apps installed from a file.")
                if (sensitiveServices) SwitchRow("Double-tap to lock", c.doubleTapLock, "Double-tap empty space on home to lock the phone") { on ->
                    // Google Play asks for a clear disclosure before sending anyone to turn on an Accessibility service.
                    if (on && !lockAccess) lockDisclosure = true else vm.setDoubleTapLock(on)
                }
                if (sensitiveServices && c.doubleTapLock && !lockAccess) {
                    FormRow("Needs Accessibility access · turn on “Spaces: double-tap to lock”", color = Form.Accent, onClick = { lockDisclosure = true })
                }
            }
        }
        if (sensitiveServices) item {
            SectionTitle("Notifications on home")
            FormCard {
                SwitchRow("Show notifications and badges", c.notesOnHome, onChange = { on -> vm.setNotesOnHome(on); if (on && !notesAccess) onAllowNotes() })
                if (c.notesOnHome && !notesAccess) FormRow("Allow notification access", "Needed to show them. They stay on your phone.", color = Form.Accent, onClick = onAllowNotes)
            }
        }
        item {
            SectionTitle("Do Not Disturb")
            FormCard {
                if (quietAccess) FormRow("Access allowed", "Quiet Spaces can hold notifications")
                else FormRow("Allow Do Not Disturb access", "Needed for Focus and Sleep to be quiet", color = Form.Accent, onClick = onAllowQuiet)
            }
        }
        if (sharing != null) item { UsageSharingSection(sharing) }
        item {
            SectionTitle("Backup")
            FormCard {
                FormRow("Export backup", "Spaces, dock and wallpaper photos in one file", onClick = onExport)
                FormRow("Import backup", "Replaces your current setup", onClick = { confirmImport = true })
            }
        }
        item {
            val context = androidx.compose.ui.platform.LocalContext.current
            val version = remember {
                runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "dev"
            }
            SectionTitle("About")
            androidx.compose.foundation.Image(
                androidx.compose.ui.res.painterResource(io.shah.spaceslauncher.R.drawable.ic_logo), "Spaces logo",
                Modifier.padding(start = 4.dp, top = 4.dp, bottom = 12.dp).size(72.dp),
            )
            FormCard {
                FormRow("Spaces", "Version $version")
                FormRow("Developer", DEVELOPER)
            }
            androidx.compose.foundation.layout.Spacer(Modifier.padding(24.dp))
        }
    }

    if (lockDisclosure) {
        AlertDialog(
            onDismissRequest = { lockDisclosure = false },
            title = { Text("Lock with a double-tap") },
            text = {
                Text(
                    "Android lets a home screen lock the phone only through an Accessibility service. " +
                        "Spaces uses it only to lock the screen when you double-tap empty space on home. " +
                        "It doesn't read the screen or what you type, and nothing is collected or shared.\n\n" +
                        "Next, turn on “Spaces: double-tap to lock” in Accessibility (on Samsung: Installed apps).",
                )
            },
            confirmButton = { TextButton(onClick = { lockDisclosure = false; vm.setDoubleTapLock(true); onAllowLock() }) { Text("Open Accessibility") } },
            dismissButton = { TextButton(onClick = { lockDisclosure = false }) { Text("Not now") } },
        )
    }
    if (gallery) {
        AlertDialog(
            onDismissRequest = { gallery = false },
            title = { Text("Add a Space") },
            text = {
                Column {
                    Presets.optional().forEach { s ->
                        val added = c.spaces.any { it.id == s.id }
                        FormRow(s.name, if (added) "Added" else GALLERY_NOTES[s.id], onClick = if (added) null else ({ gallery = false; vm.addFromGallery(s.id)?.let(onEditSpace) }))
                    }
                    FormRow("Blank Space", "Start from nothing", onClick = { gallery = false; onEditSpace(vm.addSpace(null)) })
                }
            },
            confirmButton = { TextButton(onClick = { gallery = false }) { Text("Close") } },
        )
    }
    if (pickSlot4) AppPickerDialog("Dock slot 4", apps, onDismiss = { pickSlot4 = false }) { app -> pickSlot4 = false; vm.setDockSlot4(Slot.Fixed(app.ref)) }
    deleting?.let { id ->
        val name = c.spaces.firstOrNull { it.id == id }?.name ?: return@let
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete $name?") },
            text = { Text("Its apps stay on your phone. Only this Space goes.") },
            confirmButton = { TextButton(onClick = { deleting = null; vm.deleteSpace(id) }) { Text("Delete", color = Form.Danger) } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Keep") } },
        )
    }
    if (confirmImport) {
        AlertDialog(
            onDismissRequest = { confirmImport = false },
            title = { Text("Import a backup?") },
            text = { Text("Your current Spaces are replaced by the ones in the file. If the file can't be read, nothing changes.") },
            confirmButton = { TextButton(onClick = { confirmImport = false; onImport() }) { Text("Choose file") } },
            dismissButton = { TextButton(onClick = { confirmImport = false }) { Text("Cancel") } },
        )
    }
}

/** Shown in Settings › About. */
const val DEVELOPER = "Shajmaan Sharafudheen"

/** One line on what each gallery Space is for. */
private val GALLERY_NOTES = mapOf(
    "detox" to "Phone, messages, camera and maps. Everything else hidden",
    "drive" to "Maps, music and calls in big type",
    "travel" to "Maps, tickets and translate",
    "workout" to "Timer, music and fitness. Social apps pause",
    "lounge" to "Evenings in: music, photos and calls on frosted glass",
)
