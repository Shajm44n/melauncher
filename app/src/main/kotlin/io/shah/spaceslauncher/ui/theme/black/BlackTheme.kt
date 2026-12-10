package io.shah.spaceslauncher.ui.theme.black

import io.shah.spaceslauncher.ui.common.badgeSuffix
import io.shah.spaceslauncher.ui.common.LocalBadges
import io.shah.spaceslauncher.ui.common.Badge
import io.shah.spaceslauncher.ui.common.NoteFeed
import io.shah.spaceslauncher.ui.common.WebSearchRow
import io.shah.spaceslauncher.ui.common.rememberFocusLeft
import io.shah.spaceslauncher.ui.common.countdownText
import io.shah.spaceslauncher.ui.FocusState
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.Canvas
import io.shah.spaceslauncher.ui.common.searchHint
import io.shah.spaceslauncher.ui.common.searchOnBottom
import io.shah.spaceslauncher.ui.common.searchOnTop
import io.shah.spaceslauncher.ui.common.keepTaps
import io.shah.spaceslauncher.ui.common.tapEmptyToClose
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.shah.spaceslauncher.model.Space
import io.shah.spaceslauncher.ui.HomeActions
import io.shah.spaceslauncher.ui.HomeUiState
import io.shah.spaceslauncher.ui.homePinned
import io.shah.spaceslauncher.ui.common.Dock
import io.shah.spaceslauncher.ui.common.SpaceName
import io.shah.spaceslauncher.ui.common.dateText
import io.shah.spaceslauncher.ui.common.rememberNow
import io.shah.spaceslauncher.ui.common.swipeUp
import io.shah.spaceslauncher.ui.common.timeText
import io.shah.spaceslauncher.ui.theme.HomeTheme
import io.shah.spaceslauncher.ui.theme.ThemeTokens

/** True black, big lowercase words, no icons. Sleep warms and dims the ink. */
object BlackTheme : HomeTheme {
    override val tokens = ThemeTokens(
        background = Brush.verticalGradient(listOf(Color.Black, Color.Black)),
        ink = Color(0xFFEDEDED), muted = Color(0xFF8A8A8A), accent = Color(0xFFEDEDED),
        panel = Color(0xFF111111), panelBorder = Color(0xFF333333),
        displayFont = FontFamily.SansSerif, bodyFont = FontFamily.SansSerif, iconStyle = null, dark = true,
    )

    private val sleepTokens = tokens.copy(
        ink = Color(0xCCE8B892), muted = Color(0x99A8805F), accent = Color(0xFFE8B892), panelBorder = Color(0xFF3A2C20),
    )

    override fun tokensFor(space: Space) = if (space.id == "sleep") sleepTokens else tokens

    private val dim = Color(0xFF5C5C5C)

    @Composable
    override fun Home(state: HomeUiState, actions: HomeActions) {
        val t = tokensFor(state.space)
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            if (state.drawerOpen) AllApps(state, actions, t) else Rest(state, actions, t)
        }
    }

    @Composable
    private fun Rest(state: HomeUiState, actions: HomeActions, t: ThemeTokens) {
        val now = rememberNow()
        Column(Modifier.fillMaxSize().swipeUp(actions::onOpenDrawer).safeDrawingPadding().padding(horizontal = 26.dp)) {
            SpaceName(state.space.name.lowercase(), t, actions::onOpenPicker, onLongClick = { actions.onEditSpace(state.space.id) }, modifier = Modifier.padding(top = 8.dp))
            if (state.searchOnTop) SearchLine(state.searchHint, t, actions::onOpenDrawer, Modifier.padding(top = 16.dp))
            val focus = state.focus
            if (focus != null) {
                FocusSession(focus, state.space.quiet.enabled, t, actions)
            } else {
                Spacer(Modifier.height(28.dp))
                Text(timeText(now), color = t.ink, fontSize = 44.sp, fontWeight = FontWeight.Medium, letterSpacing = (-1).sp)
                Text(dateText(now, "EEEE d").lowercase(), color = t.muted, fontSize = 20.sp)
            }
            NoteFeed(state, actions, t, Modifier.padding(top = 20.dp))
            Spacer(Modifier.weight(1f))
            if (state.showChooseApps) {
                Word("choose up to 3 apps for ${state.space.name.lowercase()}", t.muted, 22.sp) { actions.onChooseApps() }
            }
            state.homePinned.forEach { app -> Word(app.label.lowercase() + badgeSuffix(LocalBadges.current, app.ref.pkg), t.ink, 34.sp) { actions.onAppTap(app) } }
            Spacer(Modifier.height(28.dp))
            Dock(state.dock, t, actions::onAppTap)
            if (state.searchOnBottom) SearchLine(state.searchHint, t, actions::onOpenDrawer, Modifier.padding(top = 12.dp))
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End) {
                Text(
                    "all apps →", color = t.muted, fontSize = 15.sp,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = actions::onOpenDrawer).heightIn(min = 44.dp).padding(12.dp),
                )
            }
        }
    }

    /** The Focus timer: a thin ring running down, the time left, and a way out. */
    @Composable
    private fun FocusSession(f: FocusState, quiet: Boolean, t: ThemeTokens, actions: HomeActions) {
        val left = rememberFocusLeft(f.endsAtMs, f.leftMs)
        val done = left <= 0
        Box(Modifier.fillMaxWidth().padding(top = 32.dp), contentAlignment = Alignment.Center) {
            val fraction = if (f.totalMs > 0) (left.toFloat() / f.totalMs).coerceIn(0f, 1f) else 0f
            Canvas(Modifier.size(236.dp)) {
                val stroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                val inset = stroke.width / 2
                val arcSize = Size(size.width - stroke.width, size.height - stroke.width)
                drawArc(t.panelBorder, 0f, 360f, false, Offset(inset, inset), arcSize, style = stroke)
                drawArc(t.ink, -90f, 360f * fraction, false, Offset(inset, inset), arcSize, style = stroke)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (done) {
                    Text("Focus done", color = t.ink, fontSize = 34.sp, fontWeight = FontWeight.Light)
                } else {
                    Text(countdownText(left), color = t.ink, fontSize = 56.sp, fontWeight = FontWeight.Light, letterSpacing = (-2).sp)
                    Text("left · ends ${timeText(f.endsAtMs)}", color = t.muted, fontSize = 15.sp)
                }
            }
        }
        if (quiet && !done) {
            Text(
                "Notifications are held. Everything else is resting until the timer ends.",
                color = t.muted, fontSize = 15.sp, lineHeight = 22.sp, modifier = Modifier.padding(top = 24.dp),
            )
        }
        val back = if (done) f.backTo?.let { "back to $it" } ?: "leave focus" else "end focus early"
        Text(
            back, color = if (done) t.ink else t.muted, fontSize = if (done) 22.sp else 15.sp,
            modifier = Modifier.padding(top = 12.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = actions::onEndFocus)
                .heightIn(min = 48.dp).padding(vertical = 12.dp),
        )
    }

    /** Black text's search bar: just words on a hairline. */
    @Composable
    private fun SearchLine(hint: String, t: ThemeTokens, onClick: () -> Unit, modifier: Modifier = Modifier) {
        Column(modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick)) {
            Text(hint, color = t.muted, fontSize = 18.sp, fontWeight = FontWeight.Light, modifier = Modifier.heightIn(min = 44.dp).padding(top = 10.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(t.panelBorder))
        }
    }

    @Composable
    private fun Word(text: String, color: Color, size: androidx.compose.ui.unit.TextUnit, onClick: () -> Unit) {
        Text(
            text, color = color, fontSize = size, fontWeight = FontWeight.Light, letterSpacing = (-0.5).sp,
            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).heightIn(min = 48.dp).padding(vertical = 4.dp),
        )
    }

    @Composable
    private fun AllApps(state: HomeUiState, actions: HomeActions, t: ThemeTokens) {
        val list = if (state.query.isBlank()) state.allApps else state.results
        Column(Modifier.fillMaxSize().tapEmptyToClose(actions::onHome).safeDrawingPadding().imePadding().padding(horizontal = 26.dp)) {
            Box(Modifier.fillMaxWidth().padding(top = 16.dp).heightIn(min = 48.dp), contentAlignment = Alignment.CenterStart) {
                if (state.query.isEmpty()) Text(state.searchHint, color = t.muted, fontSize = 20.sp)
                BasicTextField(
                    state.query, actions::onQuery, singleLine = true,
                    textStyle = TextStyle(color = t.ink, fontSize = 20.sp), cursorBrush = SolidColor(t.ink),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(t.panelBorder))
            WebSearchRow(state, actions, t, Modifier.padding(top = 4.dp))
            Text("all apps · ${state.allApps.size}", color = t.muted, fontSize = 13.sp, modifier = Modifier.padding(top = 14.dp, bottom = 4.dp))
            LazyColumn(Modifier.fillMaxWidth().keepTaps()) {
                var last = ' '
                list.forEach { app ->
                    val letter = app.label.firstOrNull()?.lowercaseChar() ?: ' '
                    if (letter != last && state.query.isBlank()) {
                        last = letter
                        item(key = "h$letter") { Text("$letter", color = dim, fontSize = 12.sp, modifier = Modifier.padding(top = 14.dp, bottom = 2.dp)) }
                    }
                    item(key = app.ref.toString()) {
                        val paused = app.ref in state.pauseApps
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { actions.onAppTap(app) }.heightIn(min = 44.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(app.label.lowercase(), color = if (paused) dim else t.ink, fontSize = 21.sp, fontWeight = FontWeight.Light)
                            if (paused) {
                                Text(
                                    "pause", color = Color(0xFFC58A4A), fontSize = 11.sp,
                                    modifier = Modifier.padding(start = 10.dp).border(1.dp, Color(0xFF6A4A2A), RoundedCornerShape(20.dp)).padding(horizontal = 8.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
