package io.shah.spaceslauncher.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.shah.spaceslauncher.ui.HomeActions
import io.shah.spaceslauncher.ui.HomeUiState
import io.shah.spaceslauncher.ui.theme.ThemeTokens

/** Package → notification count on home, provided by HomeHost so the dock and tiles can show badges. */
val LocalBadges = staticCompositionLocalOf<Map<String, Int>> { emptyMap() }

/** A small count in the theme's accent at the top-right of an app's icon. */
@Composable
fun BoxScope.Badge(pkg: String, tokens: ThemeTokens) {
    val n = LocalBadges.current[pkg] ?: return
    Box(
        Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-4).dp).defaultMinSize(18.dp, 18.dp).clip(CircleShape).background(tokens.accent)
            .padding(horizontal = 5.dp),
        contentAlignment = Alignment.Center,
    ) { Text(if (n > 9) "9+" else "$n", color = if (tokens.dark) Color.Black else Color.White, fontSize = 11.sp) }
}

/** Black text and Art show words, not icons: the count follows the word. */
fun badgeSuffix(badges: Map<String, Int>, pkg: String): String = badges[pkg]?.let { " · $it" } ?: ""

/** Up to three recent notifications, in the theme's own panel and type. */
@Composable
fun NoteFeed(state: HomeUiState, actions: HomeActions, tokens: ThemeTokens, modifier: Modifier = Modifier, now: Long = rememberNow()) {
    if (state.notes.isEmpty()) return
    val labels = (state.allApps + state.pinned.filterNotNull() + state.dock.filterNotNull()).associate { it.ref.pkg to it.label }
    val shape = RoundedCornerShape(20.dp)
    Column(modifier.fillMaxWidth().clip(shape).background(tokens.panel).border(1.dp, tokens.panelBorder, shape).padding(vertical = 6.dp)) {
        state.notes.forEach { note ->
            Column(
                Modifier.fillMaxWidth().clickable { actions.onNoteTap(note) }.heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row {
                    Text(labels[note.pkg] ?: note.pkg, color = tokens.muted, fontFamily = tokens.bodyFont, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    Text(ago(now, note.postedAt), color = tokens.muted, fontFamily = tokens.bodyFont, fontSize = 12.sp)
                }
                if (note.title.isNotBlank()) Text(note.title, color = tokens.ink, fontFamily = tokens.bodyFont, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (note.text.isNotBlank()) Text(note.text, color = tokens.muted, fontFamily = tokens.bodyFont, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** "now", "4 min", "2 h", "3 d". */
fun ago(now: Long, at: Long): String {
    val m = ((now - at) / 60_000).coerceAtLeast(0)
    return when { m < 1 -> "now"; m < 60 -> "$m min"; m < 24 * 60 -> "${m / 60} h"; else -> "${m / (24 * 60)} d" }
}
