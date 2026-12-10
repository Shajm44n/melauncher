package io.shah.spaceslauncher.ui.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.shah.spaceslauncher.ui.theme.ThemeTokens

/** The current Space's name; tapping it opens the Space picker. */
@Composable
fun SpaceName(name: String, tokens: ThemeTokens, onClick: () -> Unit, modifier: Modifier = Modifier, size: TextUnit = 15.sp) {
    Row(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Space: $name. Change Space" }
            .heightIn(min = 44.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, color = tokens.ink, fontFamily = tokens.bodyFont, fontSize = size)
        Icon(Icons.Outlined.KeyboardArrowDown, null, tint = tokens.muted, modifier = Modifier.padding(start = 2.dp).size(18.dp))
    }
}
