package io.shah.spaceslauncher.ui.access

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.shah.spaceslauncher.apps.InstalledApp
import io.shah.spaceslauncher.ui.HomeActions
import io.shah.spaceslauncher.ui.theme.ThemeTokens
import kotlin.math.abs

private val ROW = 76.dp

/** A wheel of names: the one in the middle is big and bright; flick to turn, tap any name to open it. */
@Composable
internal fun WheelAccess(apps: List<InstalledApp>, actions: HomeActions, tokens: ThemeTokens) {
    val listState = rememberLazyListState()
    val centre by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val mid = (info.viewportStartOffset + info.viewportEndOffset) / 2
            info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - mid) }?.index ?: 0
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val pad = ((maxHeight - ROW) / 2).coerceAtLeast(0.dp)
        // The slot in the middle.
        Box(Modifier.fillMaxWidth().height(1.dp).offset(y = pad).background(tokens.panelBorder))
        Box(Modifier.fillMaxWidth().height(1.dp).offset(y = pad + ROW).background(tokens.panelBorder))
        LazyColumn(
            Modifier.fillMaxSize().testTag("wheel"), state = listState,
            contentPadding = PaddingValues(vertical = pad), flingBehavior = rememberSnapFlingBehavior(listState),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            itemsIndexed(apps, key = { _, a -> a.ref.toString() }) { i, app ->
                val d = abs(i - centre)
                Box(Modifier.fillMaxWidth().height(ROW).clickable { actions.onAppTap(app) }, contentAlignment = Alignment.Center) {
                    Text(
                        app.label, color = tokens.ink, fontFamily = tokens.displayFont, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        fontSize = if (d == 0) 36.sp else (26 - 3 * d).coerceAtLeast(17).sp,
                        modifier = Modifier.alpha(if (d == 0) 1f else (0.55f - 0.1f * d).coerceAtLeast(0.2f)),
                    )
                }
            }
        }
    }
}
