package io.shah.spaceslauncher.ui.common

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.shah.spaceslauncher.apps.InstalledApp
import io.shah.spaceslauncher.ui.theme.ThemeTokens

/** The dock: same apps in the same places across Spaces (Phone first). Empty slots stay empty. */
@Composable
fun Dock(apps: List<InstalledApp?>, tokens: ThemeTokens, onTap: (InstalledApp) -> Unit, modifier: Modifier = Modifier) {
    if (apps.isEmpty()) return
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        apps.forEach { app ->
            Box(
                Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .then(if (app != null) Modifier.clickable { onTap(app) }.semantics { contentDescription = app.label } else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    app == null -> Box(Modifier.size(10.dp).border(1.dp, tokens.panelBorder, CircleShape))
                    tokens.iconStyle != null -> Box { AppIconView(app, tokens.iconStyle, tokens.ink, 28.dp); Badge(app.ref.pkg, tokens) }
                    else -> androidx.compose.foundation.text.BasicText(
                        app.label.lowercase() + badgeSuffix(LocalBadges.current, app.ref.pkg),
                        style = androidx.compose.ui.text.TextStyle(color = tokens.ink, fontFamily = tokens.bodyFont),
                        autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 14.sp),
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).heightIn(min = 44.dp).padding(horizontal = 4.dp, vertical = 12.dp),
                    )
                }
            }
        }
    }
}
