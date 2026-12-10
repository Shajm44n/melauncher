package io.shah.spaceslauncher.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.shah.spaceslauncher.apps.InstalledApp

/** Shared look for editor and settings: quiet, dark, large touch targets. */
object Form {
    val Bg = Color(0xFF111114)
    val Card = Color(0xFF1B1B20)
    val Ink = Color(0xFFF2F1EE)
    val Muted = Color(0xFF9A9894)
    val Accent = Color(0xFFFFB37A)
    val Danger = Color(0xFFFF8A80)
}

@Composable
fun FormTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = darkColorScheme(
        primary = Form.Accent, onPrimary = Form.Bg, background = Form.Bg, surface = Form.Card,
        onSurface = Form.Ink, onBackground = Form.Ink, secondaryContainer = Color(0xFF3A2C22), onSecondaryContainer = Form.Ink,
    ),
    content = content,
)

@Composable
fun FormPage(
    title: String, onBack: () -> Unit,
    state: androidx.compose.foundation.lazy.LazyListState = androidx.compose.foundation.lazy.rememberLazyListState(),
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().background(Form.Bg).safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", tint = Form.Ink) }
            Text(title, color = Form.Ink, fontSize = 22.sp)
        }
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp), state = state, content = content)
    }
}

@Composable
fun SectionTitle(text: String) = Text(text.uppercase(), color = Form.Muted, fontSize = 12.sp, letterSpacing = 1.5.sp, modifier = Modifier.padding(top = 24.dp, bottom = 8.dp))

@Composable
fun FormCard(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Form.Card).padding(vertical = 4.dp), content = content)

@Composable
fun FormRow(title: String, subtitle: String? = null, color: Color = Form.Ink, onClick: (() -> Unit)? = null, trailing: @Composable (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = color, fontSize = 16.sp)
            subtitle?.let { Text(it, color = Form.Muted, fontSize = 13.sp) }
        }
        trailing?.invoke()
    }
}

@Composable
fun SwitchRow(title: String, checked: Boolean, subtitle: String? = null, onChange: (Boolean) -> Unit) =
    FormRow(title, subtitle, onClick = { onChange(!checked) }) {
        Switch(checked, onCheckedChange = null, colors = SwitchDefaults.colors(checkedTrackColor = Form.Accent, checkedThumbColor = Form.Bg))
    }

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun <T> ChipRow(options: List<T>, selected: T?, label: (T) -> String, onSelect: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { o ->
            FilterChip(
                selected = o == selected, onClick = { onSelect(o) }, label = { Text(label(o)) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Form.Accent, selectedLabelColor = Form.Bg, labelColor = Form.Ink),
            )
        }
    }
}

/** Full-screen app list with search. */
@Composable
fun AppPickerDialog(title: String, apps: List<InstalledApp>, onDismiss: () -> Unit, onPick: (InstalledApp) -> Unit) {
    var query by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Form.Bg).safeDrawingPadding().padding(20.dp)) {
            Text(title, color = Form.Ink, fontSize = 22.sp, fontWeight = FontWeight.Light)
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().padding(vertical = 12.dp), placeholder = { Text("Search") }, singleLine = true)
            val shown = apps.filter { query.isBlank() || it.label.contains(query.trim(), ignoreCase = true) }
            LazyColumn(Modifier.weight(1f)) {
                items(shown, key = { it.ref.toString() }) { app ->
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onPick(app) }.heightIn(min = 52.dp).padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                        Text(app.label, color = Form.Ink, fontSize = 17.sp)
                    }
                }
            }
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).clickable(onClick = onDismiss).heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                Text("Cancel", color = Form.Muted)
            }
        }
    }
}
