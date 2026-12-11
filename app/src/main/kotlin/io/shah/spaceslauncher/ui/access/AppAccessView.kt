package io.shah.spaceslauncher.ui.access

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.shah.spaceslauncher.apps.InstalledApp
import io.shah.spaceslauncher.model.AppAccess
import io.shah.spaceslauncher.model.access
import io.shah.spaceslauncher.ui.HomeActions
import io.shah.spaceslauncher.ui.HomeUiState
import io.shah.spaceslauncher.ui.common.AppIconView
import io.shah.spaceslauncher.ui.common.SearchGlyph
import io.shah.spaceslauncher.ui.common.WebSearchRow
import io.shah.spaceslauncher.ui.common.keepTaps
import io.shah.spaceslauncher.ui.common.searchHint
import io.shah.spaceslauncher.ui.common.tapEmptyToClose
import io.shah.spaceslauncher.ui.theme.ThemeTokens

/**
 * The Space's app list, opened by swiping up on home: drawn in the Space's own style ([AppAccess]) and the theme's
 * colours. Typing always works; once something is typed, results show as a plain list.
 */
@Composable
fun AppAccessView(state: HomeUiState, actions: HomeActions, themeTokens: ThemeTokens) {
    val access = state.space.access
    // Text-first looks (Black text, Night) keep names and letters; the others show line icons like their home tiles.
    val textOnly = state.space.theme == io.shah.spaceslauncher.model.ThemeId.BLACK || state.space.theme == io.shah.spaceslauncher.model.ThemeId.NIGHT
    val tokens = if (themeTokens.iconStyle == null && !textOnly) themeTokens.copy(iconStyle = io.shah.spaceslauncher.apps.IconStyle.MONO_LINE) else themeTokens
    if (access == AppAccess.DRAWER) { DrawerAccess(state, actions, tokens); return }
    if (access == AppAccess.GLASS) { GlassAccess(state, actions, tokens); return }
    Box(Modifier.fillMaxSize().background(tokens.background).tapEmptyToClose(actions::onHome)) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(horizontal = 20.dp)) {
            SearchField(state, actions, tokens, autoFocus = access == AppAccess.SEARCH || state.focusSearch, modifier = Modifier.padding(top = 12.dp))
            WebSearchRow(state, actions, tokens, Modifier.padding(top = 4.dp))
            if (access != AppAccess.SPIRAL && access != AppAccess.WHEEL) RecentStrip(state, actions, tokens)
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    state.query.isNotBlank() -> ResultList(state, actions, tokens)
                    access == AppAccess.SEARCH -> Hint("Type a name to open an app.", tokens)
                    browseList(state).isEmpty() -> Hint("No apps here yet. Add some in this Space's settings.", tokens)
                    access == AppAccess.LIST -> ListAccess(state.allApps, actions, tokens)
                    access == AppAccess.SPIRAL -> SpiralAccess(browseList(state), actions, tokens)
                    access == AppAccess.WHEEL -> WheelAccess(state.allApps, actions, tokens)
                    access == AppAccess.TILES -> TilesAccess(state.allApps, actions, tokens)
                    else -> ListAccess(state.allApps, actions, tokens)
                }
            }
        }
    }
}

/** What a browsing style shows: the spiral leads with the Space's home apps. */
internal fun browseList(state: HomeUiState): List<InstalledApp> =
    if (state.space.access != AppAccess.SPIRAL) state.allApps
    else (state.pinned.filterNotNull() + state.allApps).distinctBy { it.ref }

@Composable
internal fun Hint(text: String, tokens: ThemeTokens) =
    Text(text, color = tokens.muted, fontFamily = tokens.bodyFont, fontSize = 16.sp, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = 48.dp, start = 24.dp, end = 24.dp))

@Composable
internal fun SearchField(state: HomeUiState, actions: HomeActions, tokens: ThemeTokens, autoFocus: Boolean, modifier: Modifier = Modifier) {
    val focus = remember { FocusRequester() }
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    if (autoFocus) LaunchedEffect(Unit) { runCatching { focus.requestFocus() }; keyboard?.show() }
    // Never leave the keyboard up behind a closed drawer.
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { keyboard?.hide() } }
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(tokens.panel)
            .border(1.dp, tokens.panelBorder, RoundedCornerShape(26.dp)).heightIn(min = 52.dp).padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SearchGlyph(tokens.muted)
        Box(Modifier.weight(1f).padding(start = 12.dp), contentAlignment = Alignment.CenterStart) {
            if (state.query.isEmpty()) Text(state.searchHint, color = tokens.muted, fontFamily = tokens.bodyFont, fontSize = 16.sp)
            BasicTextField(
                state.query, actions::onQuery, singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { actions.onSubmitSearch() }),
                textStyle = TextStyle(color = tokens.ink, fontSize = 16.sp, fontFamily = tokens.bodyFont), cursorBrush = SolidColor(tokens.accent),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
        }
    }
}

/** Search results, one app per row. */
@Composable
internal fun ResultList(state: HomeUiState, actions: HomeActions, tokens: ThemeTokens) {
    if (state.results.isEmpty()) { Hint("No app called “${state.query.trim()}”.", tokens); return }
    LazyColumn(Modifier.fillMaxWidth().keepTaps().padding(top = 8.dp)) {
        items(state.results, key = { it.ref.toString() }) { app -> AppRow(app, tokens) { actions.onAppTap(app) } }
    }
}

@Composable
internal fun AppRow(app: InstalledApp, tokens: ThemeTokens, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).heightIn(min = 56.dp).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        AppGlyph(app, tokens, 36.dp)
        Text(app.label, color = tokens.ink, fontFamily = tokens.bodyFont, fontSize = 18.sp)
    }
}

/** The app's icon in the theme's style, or its first letter in a ring for themes that show names only. */
@Composable
internal fun AppGlyph(app: InstalledApp, tokens: ThemeTokens, size: Dp, modifier: Modifier = Modifier) {
    val style = tokens.iconStyle
    if (style != null) { AppIconView(app, style, tokens.ink, size, modifier); return }
    Box(modifier.size(size).clip(CircleShape).border(1.dp, tokens.panelBorder, CircleShape), contentAlignment = Alignment.Center) {
        Text(app.label.take(1).uppercase(), color = tokens.ink, fontFamily = tokens.displayFont, fontSize = (size.value * 0.42f).sp)
    }
}

/** Glyph plus its name for screen readers, for styles that show no text. */
internal fun Modifier.named(label: String) = semantics(mergeDescendants = true) { contentDescription = label }
