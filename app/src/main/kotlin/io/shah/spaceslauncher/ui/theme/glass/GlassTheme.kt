package io.shah.spaceslauncher.ui.theme.glass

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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.onSizeChanged
import io.shah.spaceslauncher.apps.InstalledApp
import io.shah.spaceslauncher.ui.HomeActions
import androidx.compose.foundation.layout.Arrangement
import io.shah.spaceslauncher.ui.common.SearchGlyph
import io.shah.spaceslauncher.ui.common.AppIconView
import io.shah.spaceslauncher.apps.IconStyle
import io.shah.spaceslauncher.model.RoleGroup
import io.shah.spaceslauncher.ui.HomeUiState
import io.shah.spaceslauncher.ui.homePinned
import io.shah.spaceslauncher.ui.common.Dock
import io.shah.spaceslauncher.ui.common.LocalWallpaper
import io.shah.spaceslauncher.ui.common.SpaceName
import io.shah.spaceslauncher.ui.common.dateText
import io.shah.spaceslauncher.ui.common.rememberNow
import io.shah.spaceslauncher.ui.common.swipeUp
import io.shah.spaceslauncher.ui.common.timeText
import io.shah.spaceslauncher.ui.theme.HomeTheme
import io.shah.spaceslauncher.ui.theme.ThemeTokens
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.IntOffset

/** Wallpaper glows through blurred panels; apps are words; swipe up to search. */
object GlassTheme : HomeTheme {
    private val shape = RoundedCornerShape(24.dp)

    override val tokens = ThemeTokens(
        background = Brush.linearGradient(listOf(Color(0xFF3B2F63), Color(0xFF1C4D5C))),
        ink = Color.White, muted = Color(0xCCFFFFFF), accent = Color(0xFFFFB199),
        panel = Color(0x29FFFFFF), panelBorder = Color(0x52FFFFFF),
        displayFont = FontFamily.SansSerif, bodyFont = FontFamily.SansSerif, iconStyle = null, dark = true,
    )

    @Composable
    override fun Home(state: HomeUiState, actions: HomeActions) {
        val wallpaper = LocalWallpaper.current
        var rootSize by remember { mutableStateOf(IntSize.Zero) }
        val backdrop: DrawScope.() -> Unit = {
            if (wallpaper != null) drawCover(wallpaper, rootSize.toSize()) else drawGlassArt(rootSize.toSize())
        }
        Box(Modifier.fillMaxSize().onSizeChanged { rootSize = it }) {
            Canvas(Modifier.fillMaxSize()) { backdrop() }
            if (state.drawerOpen) Search(state, actions, backdrop) else Rest(state, actions, backdrop)
        }
    }

    @Composable
    private fun Rest(state: HomeUiState, actions: HomeActions, backdrop: DrawScope.() -> Unit) {
        val now = rememberNow()
        Column(Modifier.fillMaxSize().swipeUp(actions::onOpenDrawer).safeDrawingPadding().padding(horizontal = 20.dp)) {
            GlassPanel(backdrop, Modifier.padding(top = 8.dp), shape = RoundedCornerShape(22.dp)) {
                SpaceName(state.space.name, tokens, actions::onOpenPicker, onLongClick = { actions.onEditSpace(state.space.id) }, modifier = Modifier.padding(horizontal = 6.dp))
            }
            if (state.searchOnTop) SearchBar(state.searchHint, backdrop, actions::onOpenDrawer, Modifier.padding(top = 16.dp))
            Spacer(Modifier.height(if (state.searchOnTop) 24.dp else 36.dp))
            Text(timeText(now), color = tokens.ink, fontSize = 68.sp, fontWeight = FontWeight.Light, letterSpacing = (-2).sp, modifier = Modifier.padding(start = 8.dp))
            Text(dateText(now, "EEEE, d MMMM"), color = tokens.muted, fontSize = 16.sp, modifier = Modifier.padding(start = 10.dp, top = 4.dp))
            if (RoleGroup.WORK_MAIL in state.space.hiddenRoles) {
                GlassPanel(backdrop, Modifier.padding(start = 4.dp, top = 16.dp), shape = RoundedCornerShape(18.dp)) {
                    Text("Work mail hidden", color = tokens.ink, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                }
            }
            NoteFeed(state, actions, tokens, Modifier.padding(top = 20.dp))
            Spacer(Modifier.weight(1f))
            val pinned = state.homePinned
            if (state.showChooseApps) {
                GlassPanel(backdrop, Modifier.fillMaxWidth()) {
                    Row("Choose up to 3 apps for ${state.space.name}") { actions.onChooseApps() }
                }
            } else if (pinned.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    pinned.chunked(2).forEach { pair ->
                        androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            pair.forEach { app -> Tile(app, backdrop, Modifier.weight(1f)) { actions.onAppTap(app) } }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Dock(state.dock, tokens, actions::onAppTap)
            if (state.searchOnBottom) {
                SearchBar(state.searchHint, backdrop, actions::onOpenDrawer, Modifier.padding(top = 14.dp, bottom = 12.dp))
            } else if (!state.searchOnTop) {
                Text(
                    "Swipe up to search", color = tokens.muted, fontSize = 13.sp,
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 12.dp, bottom = 12.dp),
                )
            } else {
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    @Composable
    private fun SearchBar(hint: String, backdrop: DrawScope.() -> Unit, onClick: () -> Unit, modifier: Modifier = Modifier) {
        GlassPanel(backdrop, modifier.fillMaxWidth()) {
            androidx.compose.foundation.layout.Row(
                Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 52.dp).padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SearchGlyph(tokens.muted)
                Text(hint, color = tokens.muted, fontSize = 16.sp, modifier = Modifier.padding(start = 12.dp))
            }
        }
    }

    /** A pinned app as a frosted tile: glyph above, name below. */
    @Composable
    private fun Tile(app: InstalledApp, backdrop: DrawScope.() -> Unit, modifier: Modifier, onClick: () -> Unit) {
        GlassPanel(backdrop, modifier.height(92.dp)) {
            Column(
                Modifier.fillMaxSize().clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick).padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Box { AppIconView(app, IconStyle.MONO_LINE, tokens.ink, 24.dp); Badge(app.ref.pkg, tokens) }
                Text(app.label, color = tokens.ink, fontSize = 17.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
        }
    }

    @Composable
    private fun Search(state: HomeUiState, actions: HomeActions, backdrop: DrawScope.() -> Unit) {
        val focus = remember { FocusRequester() }
        LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
        Column(Modifier.fillMaxSize().tapEmptyToClose(actions::onHome).safeDrawingPadding().imePadding().padding(20.dp)) {
            GlassPanel(backdrop, Modifier.fillMaxWidth()) {
                Box(Modifier.heightIn(min = 56.dp).padding(horizontal = 20.dp), contentAlignment = Alignment.CenterStart) {
                    if (state.query.isEmpty()) Text(state.searchHint, color = tokens.muted, fontSize = 17.sp)
                    BasicTextField(
                        state.query, actions::onQuery, singleLine = true,
                        textStyle = TextStyle(color = tokens.ink, fontSize = 17.sp),
                        cursorBrush = SolidColor(tokens.ink),
                        modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    )
                }
            }
            WebSearchRow(state, actions, tokens, Modifier.padding(top = 6.dp))
            Spacer(Modifier.height(14.dp))
            val list = if (state.query.isBlank()) state.allApps else state.results
            if (list.isNotEmpty()) {
                GlassPanel(backdrop, Modifier.fillMaxWidth().weight(1f, fill = false)) {
                    LazyColumn(Modifier.keepTaps().padding(8.dp)) {
                        items(list, key = { it.ref.toString() }) { app -> Row(app.label, paused = app.ref in state.pauseApps) { actions.onAppTap(app) } }
                    }
                }
            } else if (state.query.isNotBlank()) {
                Text("No app called “${state.query.trim()}”", color = tokens.muted, fontSize = 15.sp, modifier = Modifier.padding(12.dp))
            }
        }
    }

    @Composable
    private fun Row(label: String, paused: Boolean = false, onClick: () -> Unit) {
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).heightIn(min = 52.dp).padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(label, color = if (paused) tokens.muted else tokens.ink, fontSize = 19.sp)
        }
    }

    /** A translucent panel that blurs the backdrop behind it. */
    @Composable
    fun GlassPanel(backdrop: DrawScope.() -> Unit, modifier: Modifier = Modifier, shape: androidx.compose.ui.graphics.Shape = this.shape, content: @Composable BoxScope.() -> Unit) {
        var origin by remember { mutableStateOf(Offset.Zero) }
        Box(modifier.onGloballyPositioned { origin = it.positionInRoot() }.clip(shape)) {
            Canvas(Modifier.matchParentSize().blur(24.dp)) { translate(-origin.x, -origin.y) { backdrop() } }
            Box(Modifier.matchParentSize().background(tokens.panel).border(1.dp, tokens.panelBorder, shape))
            content()
        }
    }
}

/** Draw [image] to cover [size], centre-cropped. */
fun DrawScope.drawCover(image: ImageBitmap, size: Size) {
    if (size.width == 0f) return
    val scale = maxOf(size.width / image.width, size.height / image.height)
    val w = (size.width / scale).toInt(); val h = (size.height / scale).toInt()
    drawImage(
        image,
        srcOffset = IntOffset((image.width - w) / 2, (image.height - h) / 2), srcSize = IntSize(w, h),
        dstSize = IntSize(size.width.toInt(), size.height.toInt()),
    )
}
