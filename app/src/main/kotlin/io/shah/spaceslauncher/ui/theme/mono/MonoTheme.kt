package io.shah.spaceslauncher.ui.theme.mono

import io.shah.spaceslauncher.ui.common.WidgetArea
import io.shah.spaceslauncher.ui.backdrop.Scene
import io.shah.spaceslauncher.ui.backdrop.rememberSceneDrawer
import io.shah.spaceslauncher.ui.backdrop.LiveScene
import io.shah.spaceslauncher.ui.common.badgeSuffix
import io.shah.spaceslauncher.ui.common.LocalBadges
import io.shah.spaceslauncher.ui.common.Badge
import io.shah.spaceslauncher.ui.common.NoteFeed
import io.shah.spaceslauncher.ui.common.WebSearchRow
import io.shah.spaceslauncher.ui.common.searchHint
import io.shah.spaceslauncher.ui.common.searchOnBottom
import io.shah.spaceslauncher.ui.common.searchOnTop
import io.shah.spaceslauncher.ui.common.keepTaps
import io.shah.spaceslauncher.ui.common.tapEmptyToClose
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import io.shah.spaceslauncher.model.Space
import io.shah.spaceslauncher.model.showsTimePhotos
import io.shah.spaceslauncher.ui.backdrop.rememberPhotoBackdrop
import io.shah.spaceslauncher.ui.backdrop.timePhotoFor
import java.util.Calendar
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.shah.spaceslauncher.apps.IconStyle
import io.shah.spaceslauncher.apps.InstalledApp
import io.shah.spaceslauncher.ui.HomeActions
import io.shah.spaceslauncher.ui.common.SearchGlyph
import io.shah.spaceslauncher.ui.HomeUiState
import io.shah.spaceslauncher.ui.common.AppIconView
import io.shah.spaceslauncher.ui.common.Dock
import io.shah.spaceslauncher.ui.common.SpaceName
import io.shah.spaceslauncher.ui.common.dateText
import io.shah.spaceslauncher.ui.common.rememberNow
import io.shah.spaceslauncher.ui.common.swipeUp
import io.shah.spaceslauncher.ui.common.timeText
import io.shah.spaceslauncher.ui.homePinned
import io.shah.spaceslauncher.ui.theme.HomeTheme
import io.shah.spaceslauncher.ui.theme.ThemeTokens

/** Warm paper, one-line icons on rounded tiles; a pressed tile turns green. */
object MonoTheme : HomeTheme {
    private val tileShape = RoundedCornerShape(18.dp)
    /** Frosted white, so the moving colours show through softly. */
    private val tileColor = Color(0xB8FFFFFF)
    /** A soft shadow under light words, so they read on bright skies too. */
    private val shadow = TextStyle(shadow = androidx.compose.ui.graphics.Shadow(Color(0x99000000), androidx.compose.ui.geometry.Offset(0f, 2f), 12f))

    override val tokens = ThemeTokens(
        background = Brush.verticalGradient(listOf(Color(0xFFECEAE5), Color(0xFFE2DFD9))),
        ink = Color(0xFF1F1F1D), muted = Color(0xFF6B6862), accent = Color(0xFF2F7D5B),
        panel = Color(0xFFF5F3EF), panelBorder = Color(0xFFC9C5BC),
        displayFont = FontFamily.SansSerif, bodyFont = FontFamily.SansSerif, iconStyle = IconStyle.MONO_LINE, dark = false,
    )

    /** Over a real photo the words turn light; the frosted tiles keep their dark line icons. */
    private val photoTokens = tokens.copy(
        background = Brush.verticalGradient(listOf(Color(0xFF1E2630), Color(0xFF0E1318))),
        ink = Color(0xFFF7F6F2), muted = Color(0xD9E9E6DF), accent = Color(0xFF8FD3B0),
        panel = Color(0x33FFFFFF), panelBorder = Color(0x55FFFFFF), dark = true,
    )

    override fun tokensFor(space: Space) = if (space.showsTimePhotos) photoTokens else tokens

    @Composable
    override fun Home(state: HomeUiState, actions: HomeActions) {
        val t = tokensFor(state.space)
        val now = rememberNow()
        val hour = remember(now) { Calendar.getInstance().apply { timeInMillis = now }.let { it.get(Calendar.HOUR_OF_DAY) + it.get(Calendar.MINUTE) / 60f } }
        val photo = rememberPhotoBackdrop(listOfNotNull(timePhotoFor(state.space, hour)), state.liveBackgrounds, cool = true)
        Box(Modifier.fillMaxSize().background(t.background)) {
            if (photo != null) Canvas(Modifier.matchParentSize()) { photo() }
            else LiveScene(Scene.HOLO, state.liveBackgrounds, Modifier.matchParentSize())
            Rest(state, actions, t)
        }
    }

    @Composable
    private fun Rest(state: HomeUiState, actions: HomeActions, t: ThemeTokens) {
        val lift = if (t.dark) shadow else TextStyle.Default
        val now = rememberNow()
        Column(
            Modifier.fillMaxSize().swipeUp(actions::onOpenDrawer).safeDrawingPadding().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SpaceName(state.space.name, t, actions::onOpenPicker, onLongClick = { actions.onEditSpace(state.space.id) }, modifier = Modifier.align(Alignment.Start).padding(top = 8.dp))
            if (state.searchOnTop) SearchPill(state.searchHint, actions::onOpenDrawer)
            Spacer(Modifier.height(if (state.searchOnTop) 20.dp else 40.dp))
            Column(Modifier.fillMaxWidth().padding(start = 4.dp)) {
                Text(timeText(now), color = t.ink, style = lift, fontSize = 68.sp, fontWeight = FontWeight.Light, letterSpacing = (-2).sp)
                Text(dateText(now, "EEEE, d MMMM"), color = t.muted, style = lift, fontSize = 15.sp)
                // Names exactly what pauses; tap to change it in the Space editor.
                val paused = state.allApps.filter { it.ref in state.pauseApps }.map { it.label }
                if (paused.isNotEmpty()) {
                    val names = paused.take(2).joinToString(", ") + if (paused.size > 2) " +${paused.size - 2}" else ""
                    Text(
                        "$names pause ${state.space.pauseSeconds} s", color = tokens.ink, fontSize = 13.sp,
                        modifier = Modifier.padding(top = 16.dp).clip(RoundedCornerShape(16.dp)).background(tileColor)
                            .clickable { actions.onEditSpace(state.space.id) }.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
            NoteFeed(state, actions, t, Modifier.padding(top = 20.dp))
            WidgetArea(state, t)
            if (state.showChooseApps) {
                Text(
                    "Choose up to 3 apps for ${state.space.name}", color = t.accent, fontSize = 15.sp,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = actions::onChooseApps).heightIn(min = 48.dp).padding(14.dp),
                )
            }
            state.homePinned.chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    row.forEach { app -> Tile(app, label = t.ink, style = lift) { actions.onAppTap(app) } }
                    repeat(4 - row.size) { Spacer(Modifier.width(72.dp)) }
                }
            }
            Spacer(Modifier.height(24.dp))
            Dock(state.dock, t, actions::onAppTap, Modifier.padding(bottom = if (state.searchOnBottom) 0.dp else 16.dp))
            if (state.searchOnBottom) SearchPill(state.searchHint, actions::onOpenDrawer)
        }
    }

    @Composable
    private fun SearchPill(hint: String, onClick: () -> Unit) {
        Box(
            Modifier.padding(top = 14.dp, bottom = 12.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(tileColor)
                .clickable(onClick = onClick).heightIn(min = 48.dp).padding(horizontal = 20.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SearchGlyph(tokens.muted)
                Text(hint, color = tokens.muted, fontSize = 15.sp, modifier = Modifier.padding(start = 12.dp))
            }
        }
    }

    @Composable
    fun Tile(app: InstalledApp, paused: Boolean = false, label: Color = tokens.ink, style: TextStyle = TextStyle.Default, onClick: () -> Unit) {
        val source = remember { MutableInteractionSource() }
        val pressed by source.collectIsPressedAsState()
        Column(
            Modifier.width(72.dp).clickable(source, indication = null, role = Role.Button, onClick = onClick),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(60.dp)) {
                Box(
                    Modifier.size(60.dp).clip(tileShape).background(if (pressed) tokens.accent else tileColor),
                    contentAlignment = Alignment.Center,
                ) {
                    AppIconView(app, IconStyle.MONO_LINE, if (pressed) Color.White else if (paused) tokens.muted else tokens.ink, 28.dp)
                }
                Badge(app.ref.pkg, tokens)
            }
            Text(
                app.label, color = if (paused) tokens.muted else label, style = style, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }

}
