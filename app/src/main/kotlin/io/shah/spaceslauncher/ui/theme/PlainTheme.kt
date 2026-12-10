package io.shah.spaceslauncher.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.shah.spaceslauncher.ui.HomeActions
import io.shah.spaceslauncher.ui.HomeUiState
import io.shah.spaceslauncher.ui.common.Dock
import io.shah.spaceslauncher.ui.common.SpaceName

/** Fallback look, used until a theme is registered. */
object PlainTheme : HomeTheme {
    override val tokens = ThemeTokens(
        background = Brush.verticalGradient(listOf(Color(0xFF202028), Color(0xFF101014))),
        ink = Color(0xFFEDEDED), muted = Color(0xFF9A9AA2), accent = Color(0xFF7AA2FF),
        panel = Color(0x22FFFFFF), panelBorder = Color(0x33FFFFFF),
        displayFont = FontFamily.SansSerif, bodyFont = FontFamily.SansSerif, iconStyle = null, dark = true,
    )

    @Composable
    override fun Home(state: HomeUiState, actions: HomeActions) {
        Column(Modifier.fillMaxSize().background(tokens.background).safeDrawingPadding().padding(24.dp)) {
            SpaceName(state.space.name, tokens, actions::onOpenPicker)
            Spacer(Modifier.height(24.dp))
            state.pinned.filterNotNull().forEach { app ->
                Text(app.label, color = tokens.ink, fontSize = 24.sp,
                    modifier = Modifier.clickable { actions.onAppTap(app) }.padding(vertical = 8.dp))
            }
            Spacer(Modifier.weight(1f))
            Dock(state.dock, tokens, actions::onAppTap)
        }
    }
}
