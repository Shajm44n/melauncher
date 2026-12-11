package io.shah.spaceslauncher.ui.access

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.shah.spaceslauncher.ui.HomeActions
import io.shah.spaceslauncher.ui.HomeUiState
import io.shah.spaceslauncher.ui.common.WebSearchRow
import io.shah.spaceslauncher.ui.common.keepTaps
import io.shah.spaceslauncher.ui.theme.ThemeTokens

/** A sheet slides up over home with a grid of big icons; tap above it or pull the handle down to close. */
@Composable
internal fun DrawerAccess(state: HomeUiState, actions: HomeActions, tokens: ThemeTokens) {
    val shown = remember { MutableTransitionState(false).apply { targetState = true } }
    Box(Modifier.fillMaxSize().background(Color(0x59000000)).clickable(onClick = actions::onHome)) {
        AnimatedVisibility(shown, Modifier.align(Alignment.BottomCenter), enter = slideInVertically { it }) {
            Column(
                Modifier.fillMaxWidth().fillMaxHeight(0.84f)
                    .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .background(if (tokens.dark) Color(0xF5202026) else Color(0xF7FBFAF8))
                    .keepTaps().navigationBarsPadding().imePadding().padding(horizontal = 18.dp),
            ) {
                // Handle: pull down to close.
                Box(
                    Modifier.fillMaxWidth().height(28.dp).pointerInput(Unit) {
                        var pulled = 0f
                        detectVerticalDragGestures(onDragStart = { pulled = 0f }) { _, dy -> pulled += dy; if (pulled > 120f) actions.onHome() }
                    },
                    contentAlignment = Alignment.Center,
                ) { Box(Modifier.width(40.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(tokens.muted.copy(alpha = 0.5f))) }
                SearchField(state, actions, tokens, autoFocus = state.focusSearch)
                WebSearchRow(state, actions, tokens, Modifier.padding(top = 4.dp))
                RecentStrip(state, actions, tokens)
                when {
                    state.query.isNotBlank() -> ResultList(state, actions, tokens)
                    state.allApps.isEmpty() -> Hint("No apps here yet. Add some in this Space's settings.", tokens)
                    else -> LazyVerticalGrid(
                        GridCells.Fixed(4), Modifier.fillMaxWidth().padding(top = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        val groups = state.allApps.groupBy(::letterOf).toSortedMap(compareBy { if (it == "#") "~" else it })
                        groups.forEach { (letter, apps) ->
                        item(key = "h-$letter", span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                            Text(letter, color = tokens.accent, fontFamily = tokens.displayFont, fontSize = 15.sp,
                                modifier = Modifier.testTag("letter-$letter").padding(start = 6.dp, top = 4.dp))
                        }
                        items(apps, key = { it.ref.toString() }) { app ->
                            Column(
                                Modifier.clip(RoundedCornerShape(16.dp)).clickable { actions.onAppTap(app) }.padding(4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                AppGlyph(app, tokens, 56.dp)
                                Text(app.label, color = tokens.ink, fontFamily = tokens.bodyFont, fontSize = 13.sp, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
                            }
                        }
                        }
                    }
                }
            }
        }
    }
}
