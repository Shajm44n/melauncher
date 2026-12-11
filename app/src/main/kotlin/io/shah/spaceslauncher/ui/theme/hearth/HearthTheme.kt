package io.shah.spaceslauncher.ui.theme.hearth

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import io.shah.spaceslauncher.apps.IconStyle
import io.shah.spaceslauncher.apps.InstalledApp
import io.shah.spaceslauncher.ui.HomeActions
import io.shah.spaceslauncher.ui.HomeUiState
import io.shah.spaceslauncher.ui.backdrop.Scene
import io.shah.spaceslauncher.ui.backdrop.timePhotoFor
import io.shah.spaceslauncher.ui.backdrop.rememberPhotoBackdrop
import io.shah.spaceslauncher.ui.backdrop.rememberSceneDrawer
import io.shah.spaceslauncher.ui.common.AppIconView
import io.shah.spaceslauncher.ui.common.Badge
import io.shah.spaceslauncher.ui.common.Dock
import io.shah.spaceslauncher.ui.common.LocalNow
import io.shah.spaceslauncher.ui.common.LocalWallpaper
import io.shah.spaceslauncher.ui.common.NoteFeed
import io.shah.spaceslauncher.ui.common.SearchGlyph
import io.shah.spaceslauncher.ui.common.SpaceName
import io.shah.spaceslauncher.ui.common.WidgetArea
import io.shah.spaceslauncher.ui.common.dateText
import io.shah.spaceslauncher.ui.common.rememberNow
import io.shah.spaceslauncher.ui.common.swipeUp
import io.shah.spaceslauncher.ui.common.searchHint
import io.shah.spaceslauncher.ui.common.searchOnBottom
import io.shah.spaceslauncher.ui.common.searchOnTop
import io.shah.spaceslauncher.ui.common.timeText
import io.shah.spaceslauncher.ui.homePinned
import io.shah.spaceslauncher.ui.theme.HomeTheme
import io.shah.spaceslauncher.ui.theme.ThemeTokens
import io.shah.spaceslauncher.ui.theme.glass.drawCover
import java.util.Calendar

/**
 * Home: your people's photos drift slowly behind everything (or a golden-hour sky with lit windows until you add some),
 * a greeting for the time of day, warm frosted cards, and the people apps as big round buttons.
 */
/** A soft shadow so words stay readable on bright photos (a sunny sky, a white wall). */
private val lift = androidx.compose.ui.text.TextStyle(shadow = androidx.compose.ui.graphics.Shadow(Color(0x8C000000), Offset(0f, 2f), 14f))

object HearthTheme : HomeTheme {
    override val tokens = ThemeTokens(
        background = Brush.verticalGradient(listOf(Color(0xFF5B2550), Color(0xFFF58A62))),
        ink = Color(0xFFFFF6EC), muted = Color(0xDDFFE6D2), accent = Color(0xFFFFB46B),
        panel = Color(0x33FFE2C6), panelBorder = Color(0x66FFE2C6),
        displayFont = FontFamily.SansSerif, bodyFont = FontFamily.SansSerif, iconStyle = IconStyle.MONO_LINE, dark = true,
    )

    /** A greeting for [hour] (0..23). */
    fun greeting(hour: Int): String = when (hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..21 -> "Good evening"
        else -> "Good night"
    }

    @Composable
    override fun Home(state: HomeUiState, actions: HomeActions) {
        val wallpaper = LocalWallpaper.current
        var rootSize by remember { mutableStateOf(IntSize.Zero) }
        // Your photos first; else a photo wallpaper; else a real photo for the time of day; else the drawn sky.
        val now = rememberNow()
        val hour = remember(now) { Calendar.getInstance().apply { timeInMillis = now }.let { it.get(Calendar.HOUR_OF_DAY) + it.get(Calendar.MINUTE) / 60f } }
        val shown = state.space.photos.ifEmpty { listOfNotNull(timePhotoFor(state.space, hour)?.takeIf { wallpaper == null }) }
        val photos = rememberPhotoBackdrop(shown, state.liveBackgrounds)
        val scene = rememberSceneDrawer(Scene.HEARTH, state.liveBackgrounds)
        val backdrop: DrawScope.() -> Unit = photos ?: if (wallpaper != null) ({ drawCover(wallpaper, rootSize.toSize()) }) else scene
        Box(Modifier.fillMaxSize().onSizeChanged { rootSize = it }) {
            Canvas(Modifier.fillMaxSize()) { backdrop() }
            Rest(state, actions, backdrop)
        }
    }

    @Composable
    private fun Rest(state: HomeUiState, actions: HomeActions, backdrop: DrawScope.() -> Unit) {
        val now = rememberNow()
        val hour = remember(now) { Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY) }
        Column(Modifier.fillMaxSize().swipeUp(actions::onOpenDrawer).safeDrawingPadding().padding(horizontal = 20.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp).rise(0), verticalAlignment = Alignment.CenterVertically) {
                Panel(backdrop, shape = RoundedCornerShape(22.dp)) {
                    SpaceName(state.space.name, tokens, actions::onOpenPicker, onLongClick = { actions.onEditSpace(state.space.id) }, modifier = Modifier.padding(horizontal = 6.dp))
                }
                Spacer(Modifier.weight(1f))
                // Once there are photos the invite is gone; this keeps a way back to add, remove or reorder them.
                if (state.space.photos.isNotEmpty()) {
                    Panel(backdrop, Modifier.size(48.dp), CircleShape) {
                        Box(
                            Modifier.matchParentSize().clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = actions::onManagePhotos),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Outlined.PhotoLibrary, "Your photos", tint = tokens.ink, modifier = Modifier.size(22.dp)) }
                    }
                }
            }
            if (state.searchOnTop) SearchBar(state, backdrop, actions, Modifier.padding(top = 14.dp))
            Column(Modifier.padding(top = 30.dp, start = 4.dp).rise(1)) {
                Text(greeting(hour), color = tokens.ink, style = lift, fontFamily = FontFamily.SansSerif, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold, letterSpacing = (-1.5).sp, fontSize = 44.sp, lineHeight = 48.sp)
                Text(
                    "${timeText(now)} · ${dateText(now, "EEEE d MMMM")}", color = tokens.muted, style = lift, fontSize = 16.sp,
                    modifier = Modifier.padding(top = 6.dp, start = 2.dp),
                )
            }
            NoteFeed(state, actions, tokens, Modifier.padding(top = 18.dp))
            if (state.space.photos.isEmpty()) Invite(backdrop, actions, Modifier.padding(top = 22.dp).rise(2))
            WidgetArea(state, tokens, top = 18.dp)
            val pinned = state.homePinned
            if (state.showChooseApps) {
                Panel(backdrop, Modifier.fillMaxWidth()) {
                    Text(
                        "Choose apps for ${state.space.name}", color = tokens.ink, style = lift, fontSize = 18.sp,
                        modifier = Modifier.fillMaxWidth().clickable(onClick = actions::onChooseApps).padding(18.dp),
                    )
                }
            } else if (pinned.isNotEmpty()) {
                People(pinned, backdrop, actions, Modifier.rise(3))
            }
            Spacer(Modifier.height(18.dp))
            Dock(state.dock, tokens, actions::onAppTap, Modifier.rise(4))
            if (state.searchOnBottom) {
                SearchBar(state, backdrop, actions, Modifier.padding(top = 14.dp, bottom = 12.dp))
            } else if (!state.searchOnTop) {
                Text("Swipe up to search", color = tokens.muted, style = lift, fontSize = 13.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 12.dp))
            } else {
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    private fun HomeUiState.searchOnTopBar() = space.search.bar == io.shah.spaceslauncher.model.SearchBar.TOP
    private fun HomeUiState.searchOnBottomBar() = space.search.bar == io.shah.spaceslauncher.model.SearchBar.BOTTOM

    /** An empty photo frame asking for photos of your people. */
    @Composable
    private fun Invite(backdrop: DrawScope.() -> Unit, actions: HomeActions, modifier: Modifier) {
        Panel(backdrop, modifier.fillMaxWidth(), RoundedCornerShape(26.dp)) {
            Row(
                Modifier.fillMaxWidth().clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = actions::onAddPhotos)
                    .padding(12.dp)
                    .drawBehind {
                        drawRoundRect(
                            Color(0x99FFE6CC), cornerRadius = CornerRadius(18.dp.toPx()),
                            style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 7.dp.toPx()))),
                        )
                    }
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(52.dp).clip(CircleShape).background(Color(0x40FFB46B)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.AddPhotoAlternate, null, tint = tokens.ink, modifier = Modifier.size(26.dp))
                }
                Column(Modifier.padding(start = 16.dp)) {
                    Text("Add photos of your people", color = tokens.ink, style = lift, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                    Text("They'll fill this screen, drifting slowly from one to the next.", color = tokens.muted, style = lift, fontSize = 14.sp, modifier = Modifier.padding(top = 2.dp))
                }
            }
        }
    }

    /** The people apps (messages, video calls, photos) as big round buttons, four to a row. */
    @Composable
    private fun People(apps: List<InstalledApp>, backdrop: DrawScope.() -> Unit, actions: HomeActions, modifier: Modifier) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            apps.chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    row.forEach { app ->
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(18.dp))
                                .clickable(role = androidx.compose.ui.semantics.Role.Button) { actions.onAppTap(app) }.padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box {
                                Panel(backdrop, Modifier.size(66.dp), CircleShape) {
                                    Box(Modifier.matchParentSize(), contentAlignment = Alignment.Center) { AppIconView(app, IconStyle.MONO_LINE, tokens.ink, 28.dp) }
                                }
                                Badge(app.ref.pkg, tokens)
                            }
                            Text(
                                app.label, color = tokens.ink, style = lift, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }

    @Composable
    private fun SearchBar(state: HomeUiState, backdrop: DrawScope.() -> Unit, actions: HomeActions, modifier: Modifier) {
        Panel(backdrop, modifier.fillMaxWidth(), RoundedCornerShape(26.dp)) {
            Row(
                Modifier.fillMaxWidth().clickable(onClick = actions::onOpenSearch).heightIn(min = 52.dp).padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SearchGlyph(tokens.muted)
                Text(state.searchHint, color = tokens.muted, style = lift, fontSize = 16.sp, modifier = Modifier.padding(start = 12.dp))
            }
        }
    }

    /** Warm frosted glass: the backdrop blurred behind a honey tint and a soft rim. */
    @Composable
    fun Panel(backdrop: DrawScope.() -> Unit, modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(24.dp), content: @Composable BoxScope.() -> Unit) {
        var origin by remember { mutableStateOf(Offset.Zero) }
        Box(modifier.onGloballyPositioned { origin = it.positionInRoot() }.clip(shape)) {
            Canvas(Modifier.matchParentSize().blur(26.dp)) { translate(-origin.x, -origin.y) { backdrop() } }
            Box(
                Modifier.matchParentSize()
                    .background(Brush.verticalGradient(listOf(Color(0x47FFE4C8), Color(0x1FFFC89A))))
                    .border(1.dp, Brush.linearGradient(listOf(Color(0xB3FFF0DE), Color(0x1AFFE0C0), Color(0x59FFD0A0))), shape),
            )
            content()
        }
    }

    /** Each part of home rises into place a beat after the one above it when the Space opens. Still in tests. */
    @Composable
    private fun Modifier.rise(order: Int): Modifier {
        if (LocalNow.current != null) return this
        val p = remember { Animatable(0f) }
        LaunchedEffect(Unit) { kotlinx.coroutines.delay(70L * order); p.animateTo(1f, tween(520)) }
        return graphicsLayer { alpha = p.value; translationY = (1f - p.value) * 26.dp.toPx() }
    }
}
