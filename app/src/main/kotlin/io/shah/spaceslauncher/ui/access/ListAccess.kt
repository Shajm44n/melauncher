package io.shah.spaceslauncher.ui.access

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.clickable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.shah.spaceslauncher.apps.InstalledApp
import io.shah.spaceslauncher.ui.HomeActions
import io.shah.spaceslauncher.ui.common.keepTaps
import io.shah.spaceslauncher.ui.theme.ThemeTokens
import kotlinx.coroutines.launch

private val LETTERS = ('A'..'Z').map { it.toString() } + "#"

internal fun letterOf(app: InstalledApp): String {
    val first = app.label.firstOrNull() ?: return "#"
    // "É" → "E": drop the accent so Épices sits under E, not in "#".
    val base = java.text.Normalizer.normalize(first.toString(), java.text.Normalizer.Form.NFD).firstOrNull()?.uppercaseChar()
    return base?.takeIf { it in 'A'..'Z' }?.toString() ?: "#"
}

/** Line scroll A–Z with letter headings, and a rail on the right: tap or slide along it to jump. */
@Composable
internal fun ListAccess(apps: List<InstalledApp>, actions: HomeActions, tokens: ThemeTokens) {
    val groups = remember(apps) { apps.groupBy(::letterOf).toSortedMap(compareBy { if (it == "#") "~" else it }) }
    // Item index of each letter's heading.
    val starts = remember(groups) {
        var i = 0
        groups.mapValues { (_, list) -> i.also { i += list.size + 1 } }
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    fun jump(letter: String) {
        val target = LETTERS.drop(LETTERS.indexOf(letter)).firstNotNullOfOrNull { starts[it] } ?: return
        scope.launch { listState.scrollToItem(target) }
    }
    Row(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.weight(1f).keepTaps(), state = listState) {
            groups.forEach { (letter, list) ->
                item(key = "h-$letter") {
                    Text(letter, color = tokens.accent, fontFamily = tokens.displayFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
                        modifier = Modifier.padding(start = 8.dp, top = 16.dp, bottom = 4.dp))
                }
                list.forEach { app -> item(key = app.ref.toString()) { AppRow(app, tokens) { actions.onAppTap(app) } } }
            }
        }
        var railHeight = 1
        Column(
            Modifier.width(32.dp).fillMaxHeight().padding(vertical = 8.dp)
                .pointerInput(Unit) {
                    railHeight = size.height
                    detectVerticalDragGestures { change, _ ->
                        val i = (change.position.y / size.height * LETTERS.size).toInt().coerceIn(0, LETTERS.lastIndex)
                        jump(LETTERS[i])
                    }
                },
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            LETTERS.forEach { l ->
                Box(Modifier.weight(1f).width(32.dp).clickable { jump(l) }.testTag("rail-$l"), contentAlignment = Alignment.Center) {
                    Text(l, color = if (l in starts) tokens.ink else tokens.muted.copy(alpha = 0.4f), fontSize = 11.sp, textAlign = TextAlign.Center)
                }
            }
        }
    }
}
