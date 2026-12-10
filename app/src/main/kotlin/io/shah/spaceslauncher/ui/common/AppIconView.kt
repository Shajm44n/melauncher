package io.shah.spaceslauncher.ui.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import io.shah.spaceslauncher.apps.AppIcon
import io.shah.spaceslauncher.apps.IconStyle
import io.shah.spaceslauncher.apps.InstalledApp

@Composable
fun AppIconView(app: InstalledApp, style: IconStyle, tint: Color, size: Dp, modifier: Modifier = Modifier) {
    val loader = LocalIconLoader.current
    val pack = LocalIconPack.current
    val px = with(LocalDensity.current) { size.roundToPx() }
    val icon by produceState<AppIcon?>(null, app, style, px, pack) { value = loader?.load(app, style, px, pack) }
    when (val i = icon) {
        is AppIcon.Glyph -> Icon(i.vector, contentDescription = null, tint = tint, modifier = modifier.size(size))
        is AppIcon.Image -> Image(i.bitmap, contentDescription = null, modifier = modifier.size(size))
        null -> Box(modifier.size(size))
    }
}
