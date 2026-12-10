package io.shah.spaceslauncher.ui.common

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.shah.spaceslauncher.model.Space
import io.shah.spaceslauncher.ui.HeldSummary
import io.shah.spaceslauncher.ui.PauseState
import io.shah.spaceslauncher.ui.theme.ThemeTokens
import io.shah.spaceslauncher.ui.theme.themeFor

private fun Modifier.swallowTaps() = clickable(remember = null) {}

private fun Modifier.clickable(remember: Nothing?, onClick: () -> Unit) =
    this.clickable(interactionSource = MutableInteractionSource(), indication = null, onClick = onClick)

/** The breathing pause before a flagged app opens. Never blocks: "Open" unlocks at zero. */
@Composable
fun PauseOverlay(pause: PauseState, total: Int, tokens: ThemeTokens, onCancel: () -> Unit, onOpen: () -> Unit) {
    val scrim = if (tokens.dark) Color(0xE6000000) else Color(0xCCF2F0EC)
    Box(Modifier.fillMaxSize().background(scrim).swallowTaps(), contentAlignment = Alignment.Center) {
        Column(
            Modifier.padding(28.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Opening ${pause.app.label}", color = tokens.ink, fontFamily = tokens.displayFont, fontSize = 24.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(8.dp))
            Text("Take a breath first.", color = tokens.muted, fontFamily = tokens.bodyFont, fontSize = 16.sp)
            Spacer(Modifier.height(32.dp))
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { if (total == 0) 1f else 1f - pause.secondsLeft.toFloat() / total },
                    modifier = Modifier.size(96.dp), color = tokens.accent, trackColor = tokens.panelBorder, strokeWidth = 4.dp,
                )
                Text(
                    if (pause.secondsLeft > 0) "${pause.secondsLeft}" else "✓",
                    color = tokens.ink, fontFamily = tokens.displayFont, fontSize = 32.sp,
                )
            }
            Spacer(Modifier.height(36.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PillButton("Not now", tokens, filled = false, enabled = true, onClick = onCancel)
                PillButton("Open", tokens, filled = true, enabled = pause.secondsLeft == 0, onClick = onOpen)
            }
        }
    }
}

@Composable
fun PillButton(text: String, tokens: ThemeTokens, filled: Boolean, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val bg = if (filled) tokens.ink else Color.Transparent
    val fg = if (filled) (if (tokens.dark) Color.Black else Color.White) else tokens.ink
    Box(
        modifier
            .clip(RoundedCornerShape(24.dp))
            .background(if (enabled) bg else bg.copy(alpha = bg.alpha * 0.3f))
            .border(1.dp, if (filled) Color.Transparent else tokens.panelBorder, RoundedCornerShape(24.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .width(140.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (enabled) fg else fg.copy(alpha = 0.4f), fontFamily = tokens.bodyFont, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

/** Bottom sheet of Space cards; each card previews that Space's own look. */
@Composable
fun SpacePicker(
    spaces: List<Space>, currentId: String, tokens: ThemeTokens,
    onSelect: (String) -> Unit, onEdit: (String) -> Unit, onSettings: () -> Unit, onDismiss: () -> Unit,
    suggestions: Int = 0,
) {
    Box(
        Modifier.fillMaxSize().background(Color(0x99000000)).clickable(remember = null, onClick = onDismiss).statusBarsPadding().padding(top = 24.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(if (tokens.dark) Color(0xFF17171B) else Color(0xFFF7F6F3))
                .swallowTaps()
                .navigationBarsPadding()
                .padding(20.dp),
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).size(40.dp, 4.dp).clip(CircleShape).background(tokens.muted.copy(alpha = 0.5f)))
            Spacer(Modifier.height(16.dp))
            Text("Spaces", color = if (tokens.dark) Color.White else Color(0xFF16161A), fontFamily = tokens.bodyFont, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            if (suggestions > 0) {
                Text(
                    if (suggestions == 1) "1 suggestion for your Spaces" else "$suggestions suggestions for your Spaces",
                    color = tokens.muted, fontFamily = tokens.bodyFont, fontSize = 14.sp,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onSettings).heightIn(min = 44.dp).padding(vertical = 12.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            // Many Spaces scroll; Settings below stays reachable.
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                spaces.forEach { space ->
                    SpaceCard(space, space.id == currentId, onSelect = { onSelect(space.id) }, onEdit = { onEdit(space.id) })
                    Spacer(Modifier.height(10.dp))
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Text(
                    "Settings", color = tokens.muted, fontFamily = tokens.bodyFont, fontSize = 15.sp,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onSettings).heightIn(min = 44.dp).padding(12.dp),
                )
            }
        }
    }
}

@Composable
private fun SpaceCard(space: Space, current: Boolean, onSelect: () -> Unit, onEdit: () -> Unit) {
    val t = themeFor(space.theme).tokensFor(space)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(t.background)
            .border(if (current) 2.dp else 0.dp, if (current) t.accent else Color.Transparent, RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onSelect)
            .heightIn(min = 64.dp)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(space.name, color = t.ink, fontFamily = t.displayFont, fontSize = 20.sp, modifier = Modifier.weight(1f))
        if (current) {
            Text(
                "Edit", color = t.ink, fontFamily = t.bodyFont, fontSize = 14.sp,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onEdit).heightIn(min = 44.dp).padding(12.dp),
            )
        }
    }
}

/** Shown on leaving a quiet Space: how long notifications were held. */
@Composable
fun HeldCard(held: HeldSummary, tokens: ThemeTokens, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .statusBarsPadding()
            .padding(16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(if (tokens.dark) Color(0xF0202026) else Color(0xF0FFFFFF))
            .clickable(role = Role.Button, onClick = onDismiss)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "You were in ${held.spaceName} for ${durationText(held.minutes)}. Notifications were held" +
                (if (held.byApp.isEmpty()) "" else ": " + held.byApp.joinToString(" · ") { (app, n) -> "$app $n" }) + ". Pull down to see them.",
            color = if (tokens.dark) Color.White else Color(0xFF16161A), fontFamily = tokens.bodyFont, fontSize = 15.sp,
            modifier = Modifier.weight(1f),
        )
        Text("✕", color = tokens.muted, fontSize = 16.sp, modifier = Modifier.padding(start = 12.dp))
    }
}

/** A one-line tip or permission hint at the bottom of home. */
@Composable
fun HintBar(text: String, tokens: ThemeTokens, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Text(
        text,
        color = if (tokens.dark) Color.White else Color(0xFF16161A), fontFamily = tokens.bodyFont, fontSize = 14.sp, textAlign = TextAlign.Center,
        modifier = modifier
            .navigationBarsPadding()
            .padding(16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (tokens.dark) Color(0xF0202026) else Color(0xF0FFFFFF))
            .clickable(role = Role.Button, onClick = onDismiss)
            .padding(14.dp),
    )
}

/** After an automatic switch: "Switched to Work · weekday schedule", with Undo. Tap elsewhere on it to hide. */
@Composable
fun SwitchBanner(text: String, tokens: ThemeTokens, onUndo: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (tokens.dark) Color(0xF0202026) else Color(0xF0FFFFFF))
            .clickable(role = Role.Button, onClick = onDismiss)
            .padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, color = if (tokens.dark) Color.White else Color(0xFF16161A), fontFamily = tokens.bodyFont, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text(
            "Undo", color = tokens.accent, fontFamily = tokens.bodyFont, fontSize = 15.sp,
            modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onUndo).padding(horizontal = 12.dp, vertical = 12.dp),
        )
    }
}
