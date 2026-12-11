package io.shah.spaceslauncher.ui.access

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.shah.spaceslauncher.ui.HomeActions
import io.shah.spaceslauncher.ui.HomeUiState
import io.shah.spaceslauncher.ui.theme.ThemeTokens

/** The last few apps opened, newest first, shown above the A–Z list while nothing is typed. */
@Composable
internal fun RecentStrip(state: HomeUiState, actions: HomeActions, tokens: ThemeTokens, modifier: Modifier = Modifier) {
    if (state.query.isNotBlank() || state.recent.isEmpty()) return
    Column(modifier.fillMaxWidth().testTag("recent-strip")) {
        Text("Recent", color = tokens.muted, fontFamily = tokens.bodyFont, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            state.recent.forEach { app ->
                Column(
                    Modifier.width(56.dp).clip(RoundedCornerShape(14.dp)).clickable { actions.onAppTap(app) }.testTag("recent-${app.ref}").padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AppGlyph(app, tokens, 40.dp)
                    Text(app.label, color = tokens.ink, fontFamily = tokens.bodyFont, fontSize = 11.sp, maxLines = 1,
                        overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 3.dp))
                }
            }
        }
    }
}
