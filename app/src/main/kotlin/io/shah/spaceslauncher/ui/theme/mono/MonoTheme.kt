package io.shah.spaceslauncher.ui.theme.mono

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
import io.shah.spaceslauncher.model.RoleGroup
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
    private val tileColor = Color(0xFFF7F6F3)

    override val tokens = ThemeTokens(
        background = Brush.verticalGradient(listOf(Color(0xFFECEAE5), Color(0xFFE2DFD9))),
        ink = Color(0xFF1F1F1D), muted = Color(0xFF6B6862), accent = Color(0xFF2F7D5B),
        panel = Color(0xFFF5F3EF), panelBorder = Color(0xFFC9C5BC),
        displayFont = FontFamily.SansSerif, bodyFont = FontFamily.SansSerif, iconStyle = IconStyle.MONO_LINE, dark = false,
    )

    @Composable
    override fun Home(state: HomeUiState, actions: HomeActions) {
        Box(Modifier.fillMaxSize().background(tokens.background)) {
            if (state.drawerOpen) AllApps(state, actions) else Rest(state, actions)
        }
    }

    @Composable
    private fun Rest(state: HomeUiState, actions: HomeActions) {
        val now = rememberNow()
        Column(
            Modifier.fillMaxSize().swipeUp(actions::onOpenDrawer).safeDrawingPadding().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SpaceName(state.space.name, tokens, actions::onOpenPicker, onLongClick = { actions.onEditSpace(state.space.id) }, modifier = Modifier.align(Alignment.Start).padding(top = 8.dp))
            if (state.searchOnTop) SearchPill(state.searchHint, actions::onOpenDrawer)
            Spacer(Modifier.height(if (state.searchOnTop) 20.dp else 40.dp))
            Column(Modifier.fillMaxWidth().padding(start = 4.dp)) {
                Text(timeText(now), color = tokens.ink, fontSize = 68.sp, fontWeight = FontWeight.Light, letterSpacing = (-2).sp)
                Text(dateText(now, "EEEE, d MMMM"), color = tokens.muted, fontSize = 15.sp)
                if (RoleGroup.SOCIAL in state.space.pauseRoles) {
                    Text(
                        "Social apps pause ${state.space.pauseSeconds} s", color = tokens.ink, fontSize = 13.sp,
                        modifier = Modifier.padding(top = 16.dp).clip(RoundedCornerShape(16.dp)).background(tileColor).padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
            NoteFeed(state, actions, tokens, Modifier.padding(top = 20.dp))
            Spacer(Modifier.weight(1f))
            if (state.showChooseApps) {
                Text(
                    "Choose up to 3 apps for ${state.space.name}", color = tokens.accent, fontSize = 15.sp,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = actions::onChooseApps).heightIn(min = 48.dp).padding(14.dp),
                )
            }
            state.homePinned.chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    row.forEach { app -> Tile(app) { actions.onAppTap(app) } }
                    repeat(4 - row.size) { Spacer(Modifier.width(72.dp)) }
                }
            }
            Spacer(Modifier.height(24.dp))
            Dock(state.dock, tokens, actions::onAppTap, Modifier.padding(bottom = if (state.searchOnBottom) 0.dp else 16.dp))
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
    fun Tile(app: InstalledApp, paused: Boolean = false, onClick: () -> Unit) {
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
                app.label, color = if (paused) tokens.muted else tokens.ink, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }

    @Composable
    private fun AllApps(state: HomeUiState, actions: HomeActions) {
        val list = if (state.query.isBlank()) state.allApps else state.results
        Column(Modifier.fillMaxSize().tapEmptyToClose(actions::onHome).safeDrawingPadding().imePadding().padding(horizontal = 20.dp)) {
            Box(
                Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(tileColor).heightIn(min = 52.dp).padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (state.query.isEmpty()) Text(state.searchHint, color = tokens.muted, fontSize = 16.sp)
                BasicTextField(
                    state.query, actions::onQuery, singleLine = true,
                    textStyle = TextStyle(color = tokens.ink, fontSize = 16.sp), cursorBrush = SolidColor(tokens.accent),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            WebSearchRow(state, actions, tokens, Modifier.padding(top = 4.dp))
            LazyVerticalGrid(
                GridCells.Fixed(4), Modifier.fillMaxWidth().padding(top = 16.dp).keepTaps(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(list, key = { it.ref.toString() }) { app ->
                    Box(contentAlignment = Alignment.Center) { Tile(app, paused = app.ref in state.pauseApps) { actions.onAppTap(app) } }
                }
            }
        }
    }
}
