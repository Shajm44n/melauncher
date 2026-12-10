package io.shah.spaceslauncher.ui.firstrun

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role as SemRole
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import io.shah.spaceslauncher.apps.InstalledApp
import io.shah.spaceslauncher.model.AppRef
import io.shah.spaceslauncher.model.Presets

private val Bg = Color(0xFF111114)
private val Ink = Color(0xFFF2F1EE)
private val Muted = Color(0xFF9A9894)
private val Accent = Color(0xFFFFB37A)

/**
 * Four short steps, one optional permission: make Spaces the Home app (or skip), pick Spaces,
 * let Spaces learn which apps you use when (or skip), then see your apps sorted into each Space.
 */
@Composable
fun FirstRunScreen(
    onRequestHome: () -> Unit,
    hasUsageAccess: () -> Boolean,
    onRequestUsage: () -> Unit,
    sortApps: () -> Map<String, List<InstalledApp>>,
    onFinish: (Set<String>, Map<String, List<AppRef>>) -> Unit,
) {
    var step by rememberSaveable { mutableStateOf(1) }
    var chosen by rememberSaveable { mutableStateOf(Presets.builtIn().map { it.id }.toSet()) }
    Box(Modifier.fillMaxSize().background(Bg).safeDrawingPadding().padding(24.dp)) {
        when (step) {
            1 -> StepHome(onMake = { onRequestHome(); step = 2 }, onSkip = { step = 2 })
            2 -> StepSpaces(chosen, { id -> chosen = if (id in chosen) chosen - id else chosen + id }) { step = if (hasUsageAccess()) 4 else 3 }
            3 -> StepUsage(onAllow = onRequestUsage, onSkip = { step = 4 }, granted = { if (hasUsageAccess()) step = 4 })
            else -> StepSorted(chosen, sortApps, onDone = { picks -> onFinish(chosen, picks) })
        }
    }
}

@Composable
private fun Header(step: Int, title: String, body: String) {
    Column {
        Text("$step of 4", color = Muted, fontSize = 13.sp, letterSpacing = 1.sp)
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
        Header(1, "One phone,\nmany Spaces.", "Work, Home, Focus, Sleep… each Space is a different home screen, with its own look and its own apps. Fewer apps pulling at you.")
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
    "family" -> "Your people: their photos, chats and calls; work mail out of sight"
    "routine" -> "Alarm, fitness, music, news"
    "focus" -> "Only the apps you choose, notifications held"
    "sleep" -> "Alarm and audiobook, dim and warm, quiet"
    else -> ""
}


@Composable
private fun StepUsage(onAllow: () -> Unit, onSkip: () -> Unit, granted: () -> Unit) {
    // Coming back from Settings with access on moves straight to the sorted apps.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { granted() }
    Column(Modifier.fillMaxSize()) {
        Header(
            3, "Let Spaces learn which apps you use when",
            "Spaces looks at when you used each app this past week and puts it in the right Space. It stays on this phone.",
        )
        Spacer(Modifier.weight(1f))
        PrimaryButton("Allow usage access", onClick = onAllow)
        Box(
            Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(28.dp)).clickable(role = SemRole.Button, onClick = onSkip).heightIn(min = 48.dp),
            contentAlignment = Alignment.Center,
        ) { Text("Skip", color = Muted, fontSize = 15.sp) }
    }
}

private fun slotNote(id: String) = when (id) {
    "work" -> "weekdays 9–6"
    "family" -> "evenings and weekends"
    "routine" -> "mornings"
    "focus" -> "your 3 work tools"
    "sleep" -> "after 10 pm"
    else -> ""
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepSorted(chosen: Set<String>, sortApps: () -> Map<String, List<InstalledApp>>, onDone: (Map<String, List<AppRef>>) -> Unit) {
    val sorted by produceState<Map<String, List<InstalledApp>>?>(null) { value = withContext(Dispatchers.Default) { runCatching(sortApps).getOrDefault(emptyMap()) } }
    val spaces = Presets.builtIn().filter { it.id in chosen }
    Column(Modifier.fillMaxSize()) {
        Header(4, "Your apps, sorted", "From when you used them this past week. Change them any time in each Space's settings.")
        Spacer(Modifier.height(20.dp))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            val result = sorted
            if (result == null) {
                Text("Sorting…", color = Muted, fontSize = 15.sp)
            } else {
                spaces.forEach { space ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(space.name, color = Ink, fontSize = 16.sp)
                            Text(slotNote(space.id), color = Muted, fontSize = 13.sp)
                        }
                        val apps = result[space.id].orEmpty()
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (apps.isEmpty()) Chip("Usual apps", Muted) else apps.forEach { Chip(it.label, Ink) }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        PrimaryButton("Looks good", enabled = sorted != null) {
            onDone(sorted.orEmpty().filterKeys { it in chosen }.mapValues { (_, apps) -> apps.map { it.ref } }.filterValues { it.isNotEmpty() })
        }
    }
}

@Composable
private fun Chip(text: String, color: Color) {
    Text(
        text, color = color, fontSize = 14.sp,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0xFF24242A)).padding(horizontal = 12.dp, vertical = 7.dp),
    )
}
