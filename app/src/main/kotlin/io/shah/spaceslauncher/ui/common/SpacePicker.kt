package io.shah.spaceslauncher.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.shah.spaceslauncher.model.Space
import io.shah.spaceslauncher.ui.backdrop.rememberSceneDrawer
import io.shah.spaceslauncher.ui.backdrop.sceneFor
import io.shah.spaceslauncher.ui.theme.ThemeTokens
import io.shah.spaceslauncher.ui.theme.themeFor
import kotlinx.coroutines.delay

/**
 * The Space picker: a dark glass sheet with a gallery of tall cards, each a little window onto that Space's own
 * living background. The current Space glows and says "Now"; every card can be edited from its corner.
 */
@Composable
fun SpacePicker(
    spaces: List<Space>, currentId: String, tokens: ThemeTokens,
    onSelect: (String) -> Unit, onEdit: (String) -> Unit, onSettings: () -> Unit, onDismiss: () -> Unit,
    suggestions: Int = 0,
    live: Boolean = true,
) {
    val none = remember { MutableInteractionSource() }
    Box(
        Modifier.fillMaxSize().background(Color(0xB3000000)).clickable(none, null, onClick = onDismiss).statusBarsPadding().padding(top = 24.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val sheet = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
        Column(
            Modifier
                .fillMaxWidth()
                .clip(sheet)
                .background(Brush.verticalGradient(listOf(Color(0xF21C1C24), Color(0xFA0E0E13))))
                .border(1.dp, Brush.verticalGradient(listOf(Color(0x40FFFFFF), Color(0x00FFFFFF))), sheet)
                .clickable(none, null) {}
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp),
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).size(40.dp, 4.dp).clip(CircleShape).background(Color(0x55FFFFFF)))
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Spaces", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (suggestions > 0) (if (suggestions == 1) "1 suggestion for your Spaces" else "$suggestions suggestions for your Spaces")
                        else "Tap one to switch",
                        color = Color(0xB3FFFFFF), fontSize = 14.sp,
                        modifier = if (suggestions > 0) Modifier.clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button, onClick = onSettings).heightIn(min = 32.dp).padding(vertical = 6.dp) else Modifier.padding(vertical = 6.dp),
                    )
                }
                Row(
                    Modifier.clip(CircleShape).background(Color(0x1FFFFFFF)).clickable(role = Role.Button, onClick = onSettings).heightIn(min = 44.dp).padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.Settings, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Settings", color = Color.White, fontSize = 14.sp)
                }
            }
            Spacer(Modifier.height(14.dp))
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                spaces.chunked(2).forEachIndexed { row, pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pair.forEachIndexed { col, space ->
                            SpaceCard(
                                space, space.id == currentId, row * 2 + col, live,
                                onSelect = { onSelect(space.id) }, onEdit = { onEdit(space.id) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SpaceCard(space: Space, current: Boolean, index: Int, live: Boolean, onSelect: () -> Unit, onEdit: () -> Unit, modifier: Modifier) {
    val t = themeFor(space.theme).tokensFor(space)
    val scene = rememberSceneDrawer(sceneFor(space.theme), live)
    // Cards ease in one after another when the sheet opens.
    val pinned = LocalNow.current != null // screenshot tests: no entrance animation
    val enter = remember { Animatable(if (pinned) 1f else 0f) }
    LaunchedEffect(Unit) { delay(index * 40L); enter.animateTo(1f, tween(320)) }
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier
            .graphicsLayer { alpha = enter.value; translationY = (1f - enter.value) * 40f; val s = 0.94f + 0.06f * enter.value; scaleX = s; scaleY = s }
            .aspectRatio(0.78f)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onSelect)
            .border(if (current) 2.dp else 1.dp, if (current) Brush.linearGradient(listOf(t.accent, Color.White, t.accent)) else Brush.linearGradient(listOf(Color(0x55FFFFFF), Color(0x11FFFFFF))), shape),
    ) {
        Canvas(Modifier.fillMaxSize()) { scene() }
        // A soft shade at the bottom so the name always reads.
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color(0xB3000000))))
        if (current) {
            Text(
                "Now", color = Color(0xFF16161A), fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.TopStart).padding(12.dp).clip(CircleShape).background(Color(0xEEFFFFFF)).padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        Box(
            Modifier.align(Alignment.TopEnd).padding(6.dp).size(44.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onEdit),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(32.dp).clip(CircleShape).background(Color(0x40000000)).border(1.dp, Color(0x40FFFFFF), CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Edit, "Edit ${space.name}", tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
        Text(
            space.name, color = Color.White, fontFamily = t.displayFont, fontSize = 20.sp, lineHeight = 22.sp, maxLines = 2,
            modifier = Modifier.align(Alignment.BottomStart).padding(14.dp),
        )
    }
}
