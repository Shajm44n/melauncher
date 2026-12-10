package io.shah.spaceslauncher.ui.access

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.shah.spaceslauncher.apps.InstalledApp
import io.shah.spaceslauncher.ui.HomeActions
import io.shah.spaceslauncher.ui.common.keepTaps
import io.shah.spaceslauncher.ui.theme.ThemeTokens

/** Two big tiles per row with large names: easy to hit at a glance. */
@Composable
internal fun TilesAccess(apps: List<InstalledApp>, actions: HomeActions, tokens: ThemeTokens) {
    LazyVerticalGrid(
        GridCells.Fixed(2), Modifier.fillMaxSize().keepTaps().padding(top = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        items(apps, key = { it.ref.toString() }) { app ->
            Column(
                Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(24.dp)).background(tokens.panel)
                    .border(1.dp, tokens.panelBorder, RoundedCornerShape(24.dp)).clickable { actions.onAppTap(app) }.padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                AppGlyph(app, tokens, 40.dp)
                Text(app.label, color = tokens.ink, fontFamily = tokens.bodyFont, fontSize = 21.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
