package io.shah.spaceslauncher.ui.theme.frost

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import io.shah.spaceslauncher.apps.IconStyle
import io.shah.spaceslauncher.apps.InstalledApp
import io.shah.spaceslauncher.ui.HomeActions
import io.shah.spaceslauncher.ui.HomeUiState
import io.shah.spaceslauncher.ui.common.AppIconView
import io.shah.spaceslauncher.ui.common.Badge
import io.shah.spaceslauncher.ui.common.Dock
import io.shah.spaceslauncher.ui.common.LocalWallpaper
import io.shah.spaceslauncher.ui.common.NoteFeed
import io.shah.spaceslauncher.ui.common.SearchGlyph
import io.shah.spaceslauncher.ui.common.SpaceName
import io.shah.spaceslauncher.ui.common.dateText
import io.shah.spaceslauncher.ui.common.dayPercent
import io.shah.spaceslauncher.ui.common.rememberNow
import io.shah.spaceslauncher.ui.common.searchHint
import io.shah.spaceslauncher.ui.common.searchOnBottom
import io.shah.spaceslauncher.ui.common.searchOnTop
import io.shah.spaceslauncher.ui.common.swipeUp
import io.shah.spaceslauncher.ui.common.timeText
import io.shah.spaceslauncher.ui.homePinned
import io.shah.spaceslauncher.ui.theme.HomeTheme
import io.shah.spaceslauncher.ui.theme.ThemeTokens
import io.shah.spaceslauncher.ui.theme.glass.drawCover
import kotlin.math.PI
import kotlin.math.sin

/**
 * Frosted: a lamp-lit room of warm bokeh behind a dashboard of frosted cards: the day so far, the next alarm,
 * what's waiting, favourites and the dock, each on glass that blurs what's behind it.
 */
object FrostTheme : HomeTheme {
    private val card = RoundedCornerShape(28.dp)
    private val amber = Color(0xFFFFA94D)

    override val tokens = ThemeTokens(
        background = Brush.verticalGradient(listOf(Color(0xFF231A15), Color(0xFF14110F))),
        ink = Color.White, muted = Color(0xB3FFFFFF), accent = amber,
        panel = Color(0x24FFFFFF), panelBorder = Color(0x47FFFFFF),
        displayFont = FontFamily.SansSerif, bodyFont = FontFamily.SansSerif, iconStyle = IconStyle.MONO_LINE, dark = true,
    )

    @Composable
    override fun Home(state: HomeUiState, actions: HomeActions) {
        val wallpaper = LocalWallpaper.current
        var rootSize by remember { mutableStateOf(IntSize.Zero) }
        val backdrop: DrawScope.() -> Unit = {
            if (wallpaper != null) drawCover(wallpaper, rootSize.toSize()) else drawLoungeArt(rootSize.toSize())
        }
        Box(Modifier.fillMaxSize().onSizeChanged { rootSize = it }.testTag("frost")) {
            Canvas(Modifier.fillMaxSize()) { backdrop() }
            Dashboard(state, actions, backdrop)
        }
    }

    @Composable
    private fun Dashboard(state: HomeUiState, actions: HomeActions, backdrop: DrawScope.() -> Unit) {
        val now = rememberNow()
        Column(
            Modifier.fillMaxSize().swipeUp(actions::onOpenDrawer).safeDrawingPadding().padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Glass(backdrop, shape = RoundedCornerShape(22.dp)) {
                    SpaceName(state.space.name, tokens, actions::onOpenPicker, onLongClick = { actions.onEditSpace(state.space.id) }, modifier = Modifier.padding(horizontal = 6.dp))
                }
                Spacer(Modifier.weight(1f))
                if (!state.searchOnTop) {
                    Glass(backdrop, Modifier.size(48.dp), shape = CircleShape) {
                        Box(Modifier.fillMaxSize().clickable(role = Role.Button, onClick = actions::onOpenDrawer), contentAlignment = Alignment.Center) { SearchGlyph(tokens.ink) }
                    }
                }
            }
            if (state.searchOnTop) SearchBar(state.searchHint, backdrop, actions::onOpenDrawer)
            Today(now, backdrop)
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                SmallCard(backdrop, Modifier.weight(1f), { Icon(Icons.Outlined.Alarm, null, tint = amber, modifier = Modifier.size(22.dp)) },
                    state.nextAlarmMs?.let { timeText(it) } ?: "Off", state.nextAlarmMs?.let { "Alarm in ${untilText(now, it)}" } ?: "No alarm set")
                val waiting = maxOf(state.badges.values.sum(), state.notes.size)
                SmallCard(backdrop, Modifier.weight(1f), { Icon(Icons.Outlined.NotificationsNone, null, tint = amber, modifier = Modifier.size(22.dp)) },
                    "$waiting", if (waiting == 1) "notification" else "notifications")
            }
            if (state.notes.isNotEmpty()) {
                Glass(backdrop, Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(top = 14.dp)) {
                        Label("Latest", Modifier.padding(horizontal = 18.dp))
                        NoteFeed(state, actions, tokens.copy(panel = Color.Transparent, panelBorder = Color.Transparent), now = now)
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Favourites(state, actions, backdrop)
            if (state.dock.isNotEmpty()) {
                Glass(backdrop, Modifier.fillMaxWidth(), shape = RoundedCornerShape(30.dp)) {
                    Dock(state.dock, tokens, actions::onAppTap, Modifier.padding(vertical = 12.dp))
                }
            }
            if (state.searchOnBottom) SearchBar(state.searchHint, backdrop, actions::onOpenDrawer, Modifier.padding(bottom = 10.dp))
            else Text("Swipe up for apps", color = tokens.muted, fontSize = 13.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 10.dp))
        }
    }

    /** Time and date, the share of the day gone as a ring, and the day's light as a curve with now marked. */
    @Composable
    private fun Today(now: Long, backdrop: DrawScope.() -> Unit) {
        val pct = dayPercent(now)
        Glass(backdrop, Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(timeText(now), color = tokens.ink, fontSize = 60.sp, fontWeight = FontWeight.Light, letterSpacing = (-2).sp)
                        Text(dateText(now, "EEEE, d MMMM"), color = tokens.muted, fontSize = 15.sp)
                    }
                    Box(Modifier.size(96.dp), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.fillMaxSize()) {
                            val w = 9.dp.toPx(); val inset = w / 2
                            val arc = Size(size.width - w, size.height - w)
                            drawArc(Color(0x26FFFFFF), 0f, 360f, false, Offset(inset, inset), arc, style = Stroke(w))
                            drawArc(Brush.sweepGradient(listOf(Color(0xFFFFD29A), amber, Color(0xFFFF7A45), Color(0xFFFFD29A))),
                                -90f, 360f * pct / 100f, false, Offset(inset, inset), arc, style = Stroke(w, cap = StrokeCap.Round))
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$pct%", color = tokens.ink, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                            Text("of the day", color = tokens.muted, fontSize = 10.sp)
                        }
                    }
                }
                DayCurve(now, Modifier.fillMaxWidth().height(64.dp).padding(top = 14.dp))
                // Equal gaps around three labels put them under a quarter, half and three quarters of the day.
                Row(Modifier.fillMaxWidth()) {
                    Spacer(Modifier.weight(1f))
                    listOf("6:00", "12:00", "18:00").forEach { Text(it, color = tokens.muted, fontSize = 11.sp); Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }

    /** The day's light from midnight to midnight, high at noon, with a glowing dot at now. */
    @Composable
    private fun DayCurve(now: Long, modifier: Modifier) {
        val at = dayPercent(now) / 100f
        Canvas(modifier) {
            fun y(t: Float) = size.height * (0.85f - 0.7f * ((sin(2 * PI * (t - 0.25f)).toFloat() + 1f) / 2f))
            val path = Path().apply {
                moveTo(0f, y(0f))
                var t = 0f
                while (t <= 1f) { lineTo(size.width * t, y(t)); t += 0.01f }
            }
            drawPath(path, Brush.horizontalGradient(listOf(Color(0x40FFFFFF), amber, Color(0x40FFFFFF))), style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
            val dot = Offset(size.width * at, y(at))
            drawCircle(Brush.radialGradient(listOf(amber.copy(alpha = 0.6f), Color.Transparent), dot, 18.dp.toPx()), 18.dp.toPx(), dot)
            drawCircle(Color.White, 5.dp.toPx(), dot)
        }
    }

    @Composable
    private fun SmallCard(backdrop: DrawScope.() -> Unit, modifier: Modifier, icon: @Composable () -> Unit, value: String, caption: String) {
        Glass(backdrop, modifier.height(112.dp), shape = RoundedCornerShape(24.dp)) {
            Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                icon()
                Column {
                    Text(value, color = tokens.ink, fontSize = 24.sp, fontWeight = FontWeight.Medium)
                    Text(caption, color = tokens.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }

    /** Pinned apps as frosted round buttons, or an invitation to choose some. */
    @Composable
    private fun Favourites(state: HomeUiState, actions: HomeActions, backdrop: DrawScope.() -> Unit) {
        val pinned = state.homePinned
        if (!state.showChooseApps && pinned.isEmpty()) return
        Glass(backdrop, Modifier.fillMaxWidth()) {
            if (state.showChooseApps) {
                Box(
                    Modifier.fillMaxWidth().clickable(onClick = actions::onChooseApps).heightIn(min = 56.dp).padding(horizontal = 20.dp),
                    contentAlignment = Alignment.CenterStart,
                ) { Text("Choose up to 3 apps for ${state.space.name}", color = tokens.ink, fontSize = 17.sp) }
                return@Glass
            }
            Column(Modifier.padding(vertical = 14.dp)) {
                Label("Favourites", Modifier.padding(horizontal = 18.dp))
                Row(Modifier.fillMaxWidth().padding(top = 10.dp, start = 6.dp, end = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    pinned.take(4).forEach { app -> Favourite(app) { actions.onAppTap(app) } }
                }
            }
        }
    }

    @Composable
    private fun Favourite(app: InstalledApp, onClick: () -> Unit) {
        Column(
            Modifier.width(76.dp).clip(RoundedCornerShape(18.dp)).clickable(role = Role.Button, onClick = onClick).padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.size(56.dp).clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(Color(0x40FFFFFF), Color(0x14FFFFFF))))
                    .border(1.dp, Color(0x59FFFFFF), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                AppIconView(app, IconStyle.MONO_LINE, tokens.ink, 26.dp)
                Badge(app.ref.pkg, tokens)
            }
            Text(app.label, color = tokens.ink, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
        }
    }

    @Composable
    private fun Label(text: String, modifier: Modifier = Modifier) =
        Text(text, color = tokens.muted, fontSize = 13.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp, modifier = modifier)

    @Composable
    private fun SearchBar(hint: String, backdrop: DrawScope.() -> Unit, onClick: () -> Unit, modifier: Modifier = Modifier) {
        Glass(backdrop, modifier.fillMaxWidth(), shape = RoundedCornerShape(26.dp)) {
            Row(Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 52.dp).padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                SearchGlyph(tokens.muted)
                Text(hint, color = tokens.muted, fontSize = 16.sp, modifier = Modifier.padding(start = 12.dp))
            }
        }
    }

    /** Frosted glass: the room behind, blurred; a pale fill that fades down; and a rim lit from the top left. */
    @Composable
    fun Glass(backdrop: DrawScope.() -> Unit, modifier: Modifier = Modifier, shape: Shape = card, content: @Composable BoxScope.() -> Unit) {
        var origin by remember { mutableStateOf(Offset.Zero) }
        Box(modifier.onGloballyPositioned { origin = it.positionInRoot() }.clip(shape)) {
            Canvas(Modifier.matchParentSize().blur(30.dp)) { translate(-origin.x, -origin.y) { backdrop() } }
            Box(
                Modifier.matchParentSize()
                    .background(Brush.verticalGradient(listOf(Color(0x33FFFFFF), Color(0x12FFFFFF))))
                    .border(1.dp, Brush.linearGradient(listOf(Color(0x99FFFFFF), Color(0x1AFFFFFF), Color(0x40FFFFFF)), Offset.Zero, Offset.Infinite), shape),
            )
            content()
        }
    }

    private fun untilText(now: Long, at: Long): String {
        val m = ((at - now) / 60_000).coerceAtLeast(0)
        return if (m < 60) "$m min" else "${m / 60} h"
    }
}

/** Frosted's own wallpaper: a dim room lit by warm lamps, out of focus. Also rendered as the system wallpaper. */
fun DrawScope.drawLoungeArt(size: Size = this.size) {
    drawRect(Brush.linearGradient(listOf(Color(0xFF2A1F19), Color(0xFF15110F), Color(0xFF1B1A1C)), Offset.Zero, Offset(size.width, size.height)))
    fun glow(c: Color, fx: Float, fy: Float, r: Float) =
        drawCircle(Brush.radialGradient(listOf(c, c.copy(alpha = 0f)), Offset(size.width * fx, size.height * fy), size.width * r), size.width * r, Offset(size.width * fx, size.height * fy))
    glow(Color(0xFFFFB25C), 0.12f, 0.16f, 0.62f) // the big lamp
    glow(Color(0xCCFF8A3D), 0.88f, 0.08f, 0.30f)
    glow(Color(0x8CFFC27A), 0.72f, 0.46f, 0.22f)
    glow(Color(0x66FF9F55), 0.20f, 0.62f, 0.18f)
    glow(Color(0x553E6A78), 0.90f, 0.80f, 0.55f) // cool window light
    glow(Color(0x99FFB870), 0.45f, 0.92f, 0.26f)
    // Small out-of-focus lights.
    listOf(0.30f to 0.30f, 0.62f to 0.24f, 0.80f to 0.62f, 0.08f to 0.84f, 0.55f to 0.70f).forEachIndexed { i, (fx, fy) ->
        glow(Color(0x73FFD3A0), fx, fy, 0.05f + 0.015f * i)
    }
}
