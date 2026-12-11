package io.shah.spaceslauncher.ui.theme.night

import io.shah.spaceslauncher.ui.backdrop.Scene
import io.shah.spaceslauncher.ui.backdrop.rememberSceneDrawer
import io.shah.spaceslauncher.ui.backdrop.LiveScene
import io.shah.spaceslauncher.ui.common.Badge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.shah.spaceslauncher.apps.IconStyle
import io.shah.spaceslauncher.apps.InstalledApp
import io.shah.spaceslauncher.model.QuietRule
import io.shah.spaceslauncher.ui.HomeActions
import io.shah.spaceslauncher.ui.HomeUiState
import io.shah.spaceslauncher.ui.common.AppIconView
import io.shah.spaceslauncher.ui.common.SpaceName
import io.shah.spaceslauncher.ui.common.WebSearchRow
import io.shah.spaceslauncher.ui.common.keepTaps
import io.shah.spaceslauncher.ui.common.rememberNow
import io.shah.spaceslauncher.ui.common.searchHint
import io.shah.spaceslauncher.ui.common.searchOnBottom
import io.shah.spaceslauncher.ui.common.searchOnTop
import io.shah.spaceslauncher.ui.common.swipeUp
import io.shah.spaceslauncher.ui.common.tapEmptyToClose
import io.shah.spaceslauncher.ui.common.timeText
import io.shah.spaceslauncher.ui.theme.HomeTheme
import io.shah.spaceslauncher.ui.theme.ThemeTokens

/** A bedside clock: dim amber on near-black, the next alarm, three big buttons. Nothing bright. */
object NightTheme : HomeTheme {
    private val bg = Color(0xFF0B0706)
    private val tile = Color(0xFF1A100C)
    override val tokens = ThemeTokens(
        background = Brush.verticalGradient(listOf(bg, bg)),
        ink = Color(0xFFD39A62), muted = Color(0xFF9E7A5C), accent = Color(0xFFE8B07A),
        panel = tile, panelBorder = Color(0xFF3A2A20),
        displayFont = FontFamily.Serif, bodyFont = FontFamily.SansSerif, iconStyle = null, dark = true,
    )

    @Composable
    override fun Home(state: HomeUiState, actions: HomeActions) {
        Box(Modifier.fillMaxSize().background(bg)) {
            LiveScene(Scene.MOONLIT, state.liveBackgrounds, Modifier.matchParentSize())
            Rest(state, actions)
        }
    }

    @Composable
    private fun Rest(state: HomeUiState, actions: HomeActions) {
        val now = rememberNow()
        val (hh, mm) = timeText(now).split(":").let { it[0].padStart(2, '0') to it[1] }
        Column(Modifier.fillMaxSize().swipeUp(actions::onOpenDrawer).safeDrawingPadding().padding(horizontal = 28.dp)) {
            SpaceName(state.space.name, tokens.copy(ink = tokens.muted), actions::onOpenPicker, onLongClick = { actions.onEditSpace(state.space.id) }, modifier = Modifier.padding(top = 8.dp))
            if (state.searchOnTop) SearchBar(state.searchHint, actions::onOpenSearch, Modifier.padding(top = 12.dp))
            Text(
                "$hh\n$mm", color = tokens.ink, fontFamily = tokens.displayFont, fontWeight = FontWeight.ExtraLight,
                fontSize = 168.sp, lineHeight = 146.sp, letterSpacing = (-6).sp, modifier = Modifier.padding(top = 24.dp),
            )
            state.nextAlarmMs?.takeIf { it > now }?.let { alarm ->
                Text(alarmLine(now, alarm), color = tokens.ink, fontSize = 16.sp, modifier = Modifier.padding(top = 20.dp))
            }
            if (state.space.quiet.enabled) {
                Text(quietLine(state.space.quiet.allow), color = tokens.muted, fontSize = 14.sp, lineHeight = 21.sp, modifier = Modifier.padding(top = 8.dp))
            }
            Spacer(Modifier.weight(1f))
            val apps = state.pinned.filterNotNull().take(3)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                apps.forEach { app -> Tile(app, Modifier.weight(1f)) { actions.onAppTap(app) } }
            }
            state.dock.firstOrNull()?.let { phone ->
                Text(
                    phone.label, color = tokens.ink, fontSize = 15.sp,
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 12.dp).clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button) { actions.onAppTap(phone) }.heightIn(min = 48.dp).padding(horizontal = 24.dp, vertical = 14.dp),
                )
            }
            if (state.searchOnBottom) SearchBar(state.searchHint, actions::onOpenSearch, Modifier.padding(top = 4.dp, bottom = 12.dp))
            else Spacer(Modifier.height(12.dp))
        }
    }

    @Composable
    private fun Tile(app: InstalledApp, modifier: Modifier, onClick: () -> Unit) {
        Column(
            modifier.clip(RoundedCornerShape(24.dp)).background(tile).clickable(role = Role.Button, onClick = onClick).padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box { AppIconView(app, IconStyle.MONO_LINE, tokens.ink, 26.dp); Badge(app.ref.pkg, tokens) }
            Text(app.label, color = tokens.ink, fontSize = 13.sp, maxLines = 1)
        }
    }

    @Composable
    private fun SearchBar(hint: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
        Box(
            modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(tile).clickable(onClick = onClick).heightIn(min = 52.dp).padding(horizontal = 20.dp),
            contentAlignment = Alignment.CenterStart,
        ) { Text(hint, color = tokens.muted, fontSize = 16.sp) }
    }

}

/** "Alarm 6:45 · 7 h 57 min of sleep". */
fun alarmLine(now: Long, alarm: Long): String {
    val minutes = ((alarm - now) / 60_000).coerceAtLeast(0)
    return "Alarm ${timeText(alarm)} · ${minutes / 60} h ${minutes % 60} min of sleep"
}

private fun quietLine(allow: QuietRule.Allow) = "Quiet until morning. " + when (allow) {
    QuietRule.Allow.STARRED -> "Calls from starred contacts still ring."
    QuietRule.Allow.REPEAT_CALLERS -> "Repeat callers still ring."
    QuietRule.Allow.NONE -> "Only alarms."
}
