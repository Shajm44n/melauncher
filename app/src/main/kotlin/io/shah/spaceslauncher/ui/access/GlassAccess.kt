package io.shah.spaceslauncher.ui.access

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.shah.spaceslauncher.apps.InstalledApp
import io.shah.spaceslauncher.ui.HomeActions
import io.shah.spaceslauncher.ui.HomeUiState
import io.shah.spaceslauncher.ui.common.WebSearchRow
import io.shah.spaceslauncher.ui.common.keepTaps
import io.shah.spaceslauncher.ui.common.tapEmptyToClose
import io.shah.spaceslauncher.ui.theme.ThemeTokens

/**
 * Glassmorphism: home stays underneath, blurred by [io.shah.spaceslauncher.ui.HomeHost], with two soft colour
 * glows; the search bar and every app sit on frosted, translucent cards with a bright rim.
 */
@Composable
internal fun GlassAccess(state: HomeUiState, actions: HomeActions, tokens: ThemeTokens) {
    // White ink on frosted glass reads on any wallpaper; line icons follow it.
    val glassTokens = tokens.copy(ink = Color.White, muted = Color.White.copy(alpha = 0.72f), panel = GlassFill, panelBorder = Color.White.copy(alpha = 0.35f))
    Box(Modifier.fillMaxSize().testTag("glass").tapEmptyToClose(actions::onHome)) {
        Glows(tokens.accent)
        Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(horizontal = 20.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(state.space.name, color = Color.White.copy(alpha = 0.75f), fontFamily = tokens.bodyFont, fontSize = 15.sp)
                    Text("Apps", color = Color.White, fontFamily = tokens.displayFont, fontSize = 34.sp, fontWeight = FontWeight.SemiBold)
                }
                Box(
                    Modifier.size(48.dp).glass(CircleShape).clickable(onClick = actions::onHome).testTag("glass-close"),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Outlined.Close, "Close", tint = Color.White) }
            }
            Box(Modifier.glass(RoundedCornerShape(26.dp))) { SearchField(state, actions, glassTokens, autoFocus = state.focusSearch) }
            WebSearchRow(state, actions, glassTokens, Modifier.padding(top = 4.dp))
            RecentStrip(state, actions, glassTokens)
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    state.query.isNotBlank() -> Box(Modifier.padding(top = 12.dp).glass(RoundedCornerShape(28.dp)).padding(8.dp)) { ResultList(state, actions, glassTokens) }
                    state.allApps.isEmpty() -> Hint("No apps here yet. Add some in this Space's settings.", glassTokens)
                    else -> GlassGrid(state.allApps, actions, glassTokens)
                }
            }
        }
    }
}

@Composable
private fun GlassGrid(apps: List<InstalledApp>, actions: HomeActions, tokens: ThemeTokens) {
    LazyVerticalGrid(
        GridCells.Fixed(3), Modifier.fillMaxSize().keepTaps().padding(top = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(apps, key = { it.ref.toString() }) { app ->
            Column(
                Modifier.fillMaxWidth().aspectRatio(0.92f).glass(RoundedCornerShape(26.dp)).clickable { actions.onAppTap(app) }.padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                AppGlyph(app, tokens, 44.dp)
                Text(
                    app.label, color = Color.White, fontFamily = tokens.bodyFont, fontSize = 13.sp, textAlign = TextAlign.Center,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 10.dp),
                )
            }
        }
    }
}

/** Two large, soft glows behind the glass: the theme's accent and a cool counterpart. */
@Composable
private fun Glows(accent: Color) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x33000000), Color(0x66000000))))) {
        Glow(accent.copy(alpha = 0.55f), maxWidth * 0.95f, Modifier.offset(x = -maxWidth * 0.3f, y = maxHeight * 0.12f))
        Glow(Color(0x8C7C9CFF), maxWidth * 0.85f, Modifier.offset(x = maxWidth * 0.45f, y = maxHeight * 0.55f))
    }
}

@Composable
private fun Glow(color: Color, size: Dp, modifier: Modifier) =
    Box(modifier.size(size).background(Brush.radialGradient(listOf(color, Color.Transparent)), CircleShape))

private val GlassFill = Color.White.copy(alpha = 0.14f)

/** Frosted glass: a translucent white fill that fades down, and a rim brighter at the top-left, as if lit. */
internal fun Modifier.glass(shape: Shape): Modifier = this
    .clip(shape)
    .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.08f))))
    .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.7f), Color.White.copy(alpha = 0.12f)), start = Offset.Zero, end = Offset.Infinite), shape)
