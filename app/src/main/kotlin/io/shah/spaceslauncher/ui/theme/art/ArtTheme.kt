package io.shah.spaceslauncher.ui.theme.art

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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import io.shah.spaceslauncher.ui.HomeActions
import io.shah.spaceslauncher.ui.HomeUiState
import io.shah.spaceslauncher.ui.common.Dock
import io.shah.spaceslauncher.ui.common.LocalWallpaper
import io.shah.spaceslauncher.ui.common.SpaceName
import io.shah.spaceslauncher.ui.common.dateText
import io.shah.spaceslauncher.ui.common.hourOf
import io.shah.spaceslauncher.ui.common.rememberNow
import io.shah.spaceslauncher.ui.common.swipeUp
import io.shah.spaceslauncher.ui.common.timeText
import io.shah.spaceslauncher.ui.homePinned
import io.shah.spaceslauncher.ui.theme.HomeTheme
import io.shah.spaceslauncher.ui.theme.ThemeTokens
import io.shah.spaceslauncher.ui.theme.glass.drawCover

/** A generated landscape that follows the time of day, a big serif clock, and a sheet of apps. */
object ArtTheme : HomeTheme {
    override val tokens = ThemeTokens(
        background = Brush.verticalGradient(listOf(Color(0xFF13213A), Color(0xFF3B2D4F), Color(0xFFC46B4E))),
        ink = Color(0xFFFFF4E8), muted = Color(0xCCFFE6D2), accent = Color(0xFFFFB37A),
        panel = Color(0xDB1A1424), panelBorder = Color(0x33FFE6D2),
        displayFont = FontFamily.Serif, bodyFont = FontFamily.SansSerif, iconStyle = null, dark = true,
    )

    /** Same seed per Space, so a Space keeps its landscape. */
    fun seedFor(spaceId: String): Long = spaceId.hashCode().toLong()

    @Composable
    override fun Home(state: HomeUiState, actions: HomeActions) {
        val now = rememberNow()
        val palette = ArtGenerator.palette(hourOf(now))
        val wallpaper = LocalWallpaper.current
        Box(Modifier.fillMaxSize()) {
            Canvas(Modifier.fillMaxSize()) {
                if (wallpaper != null) drawCover(wallpaper, size) else ArtGenerator.draw(this, palette, seedFor(state.space.id))
            }
            Rest(state, actions, now)
            if (state.drawerOpen) Sheet(state, actions)
        }
    }

    @Composable
    private fun Rest(state: HomeUiState, actions: HomeActions, now: Long) {
        Column(
            Modifier.fillMaxSize().swipeUp(actions::onOpenDrawer).safeDrawingPadding().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SpaceName(state.space.name, tokens, actions::onOpenPicker, onLongClick = { actions.onEditSpace(state.space.id) }, modifier = Modifier.align(Alignment.Start).padding(top = 8.dp))
            if (state.searchOnTop) SearchPill(state.searchHint, actions::onOpenDrawer, Modifier.padding(top = 16.dp))
            Spacer(Modifier.height(if (state.searchOnTop) 24.dp else 40.dp))
            Text(timeText(now), color = tokens.ink, fontSize = 92.sp, fontFamily = tokens.displayFont, fontWeight = FontWeight.Normal, letterSpacing = (-2).sp)
            Text(dateText(now, "EEEE · d MMMM").uppercase(), color = tokens.muted, fontSize = 13.sp, letterSpacing = 3.sp)
            NoteFeed(state, actions, tokens, Modifier.padding(top = 20.dp))
            Spacer(Modifier.weight(1f))
            if (state.showChooseApps) Word("CHOOSE UP TO 3 APPS", actions::onChooseApps)
            state.homePinned.forEach { app -> Word(app.label.uppercase() + badgeSuffix(LocalBadges.current, app.ref.pkg)) { actions.onAppTap(app) } }
            Spacer(Modifier.height(20.dp))
            Dock(state.dock, tokens, actions::onAppTap)
            when {
                state.searchOnBottom -> SearchPill(state.searchHint, actions::onOpenDrawer, Modifier.padding(top = 14.dp, bottom = 12.dp))
                state.searchOnTop -> Spacer(Modifier.height(20.dp))
                else -> Text("Swipe up for apps", color = tokens.muted, fontSize = 12.sp, letterSpacing = 1.sp, modifier = Modifier.padding(vertical = 12.dp))
            }
        }
    }

    /** Art's search bar: a soft dark pill with serif words. */
    @Composable
    private fun SearchPill(hint: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
        Box(
            modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(tokens.panel).clickable(onClick = onClick)
                .heightIn(min = 52.dp).padding(horizontal = 22.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                io.shah.spaceslauncher.ui.common.SearchGlyph(tokens.muted)
                Text(hint, color = tokens.muted, fontSize = 17.sp, fontFamily = tokens.displayFont, modifier = Modifier.padding(start = 12.dp))
            }
        }
    }

    @Composable
    private fun Word(text: String, onClick: () -> Unit) {
        Text(
            text, color = tokens.ink, fontSize = 17.sp, letterSpacing = 4.sp,
            modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 14.dp),
        )
    }

    @Composable
    private fun Sheet(state: HomeUiState, actions: HomeActions) {
        val list = if (state.query.isBlank()) state.allApps else state.results
        Box(Modifier.fillMaxSize().tapEmptyToClose(actions::onHome), contentAlignment = Alignment.BottomCenter) {
            Column(
                Modifier.fillMaxWidth().fillMaxHeight(0.78f).keepTaps()
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(tokens.panel)
                    .safeDrawingPadding().imePadding().padding(horizontal = 24.dp),
            ) {
                Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 10.dp).clip(RoundedCornerShape(2.dp)).background(tokens.panelBorder).height(4.dp).fillMaxWidth(0.12f))
                Box(Modifier.fillMaxWidth().padding(top = 14.dp).heightIn(min = 48.dp), contentAlignment = Alignment.CenterStart) {
                    if (state.query.isEmpty()) Text(state.searchHint, color = tokens.muted, fontSize = 18.sp, fontFamily = tokens.displayFont)
                    BasicTextField(
                        state.query, actions::onQuery, singleLine = true,
                        textStyle = TextStyle(color = tokens.ink, fontSize = 18.sp, fontFamily = tokens.displayFont),
                        cursorBrush = SolidColor(tokens.ink), modifier = Modifier.fillMaxWidth(),
                    )
                }
                WebSearchRow(state, actions, tokens)
                LazyColumn(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    items(list, key = { it.ref.toString() }) { app ->
                        val paused = app.ref in state.pauseApps
                        Text(
                            app.label, color = if (paused) tokens.muted.copy(alpha = 0.5f) else tokens.ink, fontSize = 22.sp, fontFamily = tokens.displayFont,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { actions.onAppTap(app) }.heightIn(min = 48.dp).padding(vertical = 10.dp),
                        )
                    }
                }
            }
        }
    }
}
