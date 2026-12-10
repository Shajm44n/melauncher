package io.shah.spaceslauncher.ui.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.shah.spaceslauncher.model.SearchBar
import io.shah.spaceslauncher.ui.HomeActions
import io.shah.spaceslauncher.ui.HomeUiState
import io.shah.spaceslauncher.ui.theme.ThemeTokens

/** The Space's search bar belongs at the top of its home screen. */
val HomeUiState.searchOnTop: Boolean get() = space.search.bar == SearchBar.TOP

/** The Space's search bar belongs at the bottom of its home screen. */
val HomeUiState.searchOnBottom: Boolean get() = space.search.bar == SearchBar.BOTTOM

/** Words in the Space's search field before anything is typed. */
val HomeUiState.searchHint: String get() = space.search.hintText

/** "Search the web for …" under the field, when the Space allows web search and something is typed. */
@Composable
fun WebSearchRow(state: HomeUiState, actions: HomeActions, tokens: ThemeTokens, modifier: Modifier = Modifier) {
    val q = state.query.trim()
    if (q.isEmpty() || !state.space.search.web) return
    Text(
        "Search the web for “$q”", color = tokens.accent, fontSize = 15.sp,
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { actions.onWebSearch(q) }
            .heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 14.dp),
    )
}
