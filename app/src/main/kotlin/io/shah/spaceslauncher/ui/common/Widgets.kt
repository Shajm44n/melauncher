package io.shah.spaceslauncher.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import io.shah.spaceslauncher.model.WidgetRef
import io.shah.spaceslauncher.model.showsWidgets
import io.shah.spaceslauncher.ui.HomeUiState
import io.shah.spaceslauncher.ui.theme.ThemeTokens

/** Draws one Android widget; the app provides one backed by its widget host, tests a fake. */
fun interface WidgetRenderer {
    @Composable
    fun Widget(ref: WidgetRef, modifier: Modifier)
}

val LocalWidgetRenderer = compositionLocalOf<WidgetRenderer?> { null }

/**
 * The free middle of home: the Space's widgets, stacked with rounded corners and scrolling when they don't all fit,
 * or just empty space when there are none (always in Black text and Night).
 */
@Composable
fun ColumnScope.WidgetArea(state: HomeUiState, tokens: ThemeTokens, top: Dp = 16.dp) {
    val space = state.space
    val renderer = LocalWidgetRenderer.current
    if (!space.showsWidgets || space.widgets.isEmpty() || renderer == null) { Spacer(Modifier.weight(1f)); return }
    Column(
        Modifier.padding(top = top, bottom = 12.dp).weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        space.widgets.forEach { w ->
            renderer.Widget(w, Modifier.fillMaxWidth().height(w.heightDp.dp).clip(RoundedCornerShape(22.dp)))
        }
    }
}
