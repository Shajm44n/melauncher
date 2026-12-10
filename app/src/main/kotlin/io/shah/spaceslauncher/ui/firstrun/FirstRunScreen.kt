package io.shah.spaceslauncher.ui.firstrun

import android.os.Process
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role as SemRole
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.shah.spaceslauncher.apps.IconLoader
import io.shah.spaceslauncher.apps.InstalledApp
import io.shah.spaceslauncher.model.AppRef
import io.shah.spaceslauncher.model.Presets
import io.shah.spaceslauncher.model.Role
import io.shah.spaceslauncher.model.Slot
import io.shah.spaceslauncher.model.Space
import io.shah.spaceslauncher.ui.HomeActions
import io.shah.spaceslauncher.ui.HomeUiState
import io.shah.spaceslauncher.ui.common.LocalIconLoader
import io.shah.spaceslauncher.ui.theme.displayName
import io.shah.spaceslauncher.ui.theme.themeFor

private val Bg = Color(0xFF111114)
private val Ink = Color(0xFFF2F1EE)
private val Muted = Color(0xFF9A9894)
private val Accent = Color(0xFFFFB37A)

/**
 * Three steps, under a minute, no permission prompts: make Spaces the Home app (or skip),
 * pick Spaces, then see each Space in its own look and start.
 */
@Composable
fun FirstRunScreen(onRequestHome: () -> Unit, onFinish: (Set<String>) -> Unit) {
    var step by rememberSaveable { mutableStateOf(1) }
    var chosen by rememberSaveable { mutableStateOf(Presets.builtIn().map { it.id }.toSet()) }
    Box(Modifier.fillMaxSize().background(Bg).safeDrawingPadding().padding(24.dp)) {
        when (step) {
            1 -> StepHome(onMake = { onRequestHome(); step = 2 }, onSkip = { step = 2 })
            2 -> StepSpaces(chosen, { id -> chosen = if (id in chosen) chosen - id else chosen + id }) { step = 3 }
            else -> StepLooks(chosen) { onFinish(chosen) }
        }
    }
}

@Composable
private fun Header(step: Int, title: String, body: String) {
    Column {
        Text("$step of 3", color = Muted, fontSize = 13.sp, letterSpacing = 1.sp)
        Spacer(Modifier.height(10.dp))
        Text(title, color = Ink, fontSize = 32.sp, fontWeight = FontWeight.Light, lineHeight = 38.sp)
        Spacer(Modifier.height(10.dp))
        Text(body, color = Muted, fontSize = 16.sp, lineHeight = 22.sp)
    }
}

@Composable
private fun PrimaryButton(text: String, enabled: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(if (enabled) Ink else Color(0xFF2A2A2E))
            .clickable(enabled = enabled, role = SemRole.Button, onClick = onClick).heightIn(min = 56.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = if (enabled) Bg else Muted, fontSize = 17.sp, fontWeight = FontWeight.Medium) }
}

@Composable
private fun StepHome(onMake: () -> Unit, onSkip: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Header(1, "One phone,\nmany Spaces.", "Work, Family, Focus, Sleep… each Space is a different home screen, with its own look and its own apps. Fewer apps pulling at you.")
        Spacer(Modifier.weight(1f))
        PrimaryButton("Make Spaces your Home", onClick = onMake)
        Box(
            Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(28.dp)).clickable(role = SemRole.Button, onClick = onSkip).heightIn(min = 48.dp),
            contentAlignment = Alignment.Center,
        ) { Text("Skip", color = Muted, fontSize = 15.sp) }
    }
}

@Composable
private fun StepSpaces(chosen: Set<String>, onToggle: (String) -> Unit, onNext: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Header(2, "Pick your Spaces", "You can add, change or remove them any time.")
        Spacer(Modifier.height(20.dp))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Presets.builtIn().forEach { space ->
                val on = space.id in chosen
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .toggleable(on, role = SemRole.Checkbox) { onToggle(space.id) }
                        .heightIn(min = 64.dp).padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(space.name, color = Ink, fontSize = 19.sp)
                        Text(blurb(space.id), color = Muted, fontSize = 13.sp)
                    }
                    Checkbox(on, onCheckedChange = null, colors = CheckboxDefaults.colors(checkedColor = Accent, checkmarkColor = Bg, uncheckedColor = Muted))
                }
            }
        }
        PrimaryButton("Next", enabled = chosen.isNotEmpty(), onClick = onNext)
    }
}

private fun blurb(id: String) = when (id) {
    "work" -> "Work apps up front; social apps ask you to pause"
    "family" -> "Chats, photos, video calls; work mail out of sight"
    "routine" -> "Alarm, fitness, music, news"
    "focus" -> "Only the apps you choose, notifications held"
    "sleep" -> "Alarm and audiobook, dim and warm, quiet"
    else -> ""
}

@Composable
private fun StepLooks(chosen: Set<String>, onStart: () -> Unit) {
    val spaces = Presets.builtIn().filter { it.id in chosen }
    Column(Modifier.fillMaxSize()) {
        Header(3, "Each Space,\nits own look", "Change any of them later from the Space editor.")
        Spacer(Modifier.height(20.dp))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            spaces.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    row.forEach { space -> LookCard(space, Modifier.weight(1f)) }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        PrimaryButton("Start", onClick = onStart)
    }
}

/** A Space's real home screen in its own theme, as a picture with the Space's name under it. */
@Composable
private fun LookCard(space: Space, modifier: Modifier) {
    Column(modifier.semantics(mergeDescendants = true) { contentDescription = "${space.name}, ${space.theme.displayName}" }) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(412f / 884f).clip(RoundedCornerShape(18.dp)).border(1.dp, Color(0xFF2E2E33), RoundedCornerShape(18.dp)),
        ) {
            Box(Modifier.matchParentSize().clearAndSetSemantics {}) { ThemePreview(space) }
        }
        Text(space.name, color = Ink, fontSize = 15.sp, modifier = Modifier.padding(top = 8.dp, start = 4.dp))
        Text(space.theme.displayName, color = Muted, fontSize = 12.sp, modifier = Modifier.padding(start = 4.dp))
    }
}

/** The theme's real home screen, drawn at phone size and scaled down, with made-up apps. */
@Composable
private fun ThemePreview(space: Space) {
    var boxWidthPx by remember { mutableStateOf(0) }
    val phoneW = 412.dp
    val phoneH = 884.dp
    val scale = with(LocalDensity.current) { if (boxWidthPx == 0) 0.3f else boxWidthPx / phoneW.toPx() }
    val state = remember(space) { previewState(space) }
    Box(Modifier.fillMaxSize().onSizeChanged { boxWidthPx = it.width }) {
        CompositionLocalProvider(LocalIconLoader provides previewIcons) {
            Box(
                Modifier.wrapContentSize(Alignment.TopStart, unbounded = true).requiredSize(phoneW, phoneH)
                    .graphicsLayer { scaleX = scale; scaleY = scale; transformOrigin = TransformOrigin(0f, 0f) },
            ) { themeFor(space.theme).Home(state, InertActions) }
        }
    }
}

private val previewApps: Map<Role, InstalledApp> = listOf(
    Role.PHONE to "Phone", Role.MESSAGES to "Messages", Role.CAMERA to "Camera", Role.MAPS to "Maps",
    Role.MAIL to "Mail", Role.CALENDAR to "Calendar", Role.CHAT to "Chat", Role.PHOTOS to "Photos",
    Role.ALARM to "Alarm", Role.FITNESS to "Fitness", Role.MUSIC to "Music", Role.NEWS to "News",
    Role.DOCS to "Docs", Role.VIDEO_CALL to "Video call", Role.AUDIOBOOK to "Audiobook", Role.TIMER to "Timer",
).associate { (role, label) -> role to InstalledApp(AppRef("preview.${role.name.lowercase()}", "Main", 0), label, Process.myUserHandle()) }

private val previewIcons = IconLoader(drawables = { null }, roleOf = { app -> previewApps.entries.firstOrNull { it.value == app }?.key })

private fun previewState(space: Space): HomeUiState {
    val spaces = listOf(space)
    val a = previewApps
    return HomeUiState(
        space = space, spaces = spaces,
        pinned = space.pinned.mapNotNull { (it as? Slot.ForRole)?.role?.let(a::get) },
        dock = (space.dockOverride ?: Presets.defaultDock()).mapNotNull { (it as? Slot.ForRole)?.role?.let(a::get) },
        allApps = a.values.sortedBy { it.label },
        threeFingerSwipe = false,
    )
}

private object InertActions : HomeActions {
    override fun onAppTap(app: InstalledApp) = Unit
    override fun onPauseCancel() = Unit
    override fun onPauseOpenNow() = Unit
    override fun onQuery(q: String) = Unit
    override fun onSelectSpace(id: String) = Unit
    override fun onNextSpace() = Unit
    override fun onPreviousSpace() = Unit
    override fun onOpenPicker() = Unit
    override fun onOpenDrawer() = Unit
    override fun onClosePicker() = Unit
    override fun onDismissHeld() = Unit
    override fun onDismissHint() = Unit
    override fun onHome() = Unit
    override fun onChooseApps() = Unit
    override fun onEditSpace(id: String) = Unit
    override fun onOpenSettings() = Unit
    override fun onWebSearch(query: String) = Unit
}
