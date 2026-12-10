package io.shah.spaceslauncher.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import io.shah.spaceslauncher.apps.IconStyle
import io.shah.spaceslauncher.model.ThemeId
import io.shah.spaceslauncher.ui.HomeActions
import io.shah.spaceslauncher.ui.HomeUiState

/** The colours and type a theme lends to shared pieces (dock, picker, pause screen, cards). */
data class ThemeTokens(
    val background: Brush,
    val ink: Color,
    val muted: Color,
    val accent: Color,
    val panel: Color,
    val panelBorder: Color,
    val displayFont: FontFamily,
    val bodyFont: FontFamily,
    /** null = the theme shows app names, not icons. */
    val iconStyle: IconStyle?,
    val dark: Boolean,
)

/** One complete look: a whole home screen, app list and search. Shared overlays use [tokens]. */
interface HomeTheme {
    val tokens: ThemeTokens

    @Composable
    fun Home(state: HomeUiState, actions: HomeActions)
}

private val registry = mutableMapOf<ThemeId, HomeTheme>()

fun registerTheme(id: ThemeId, theme: HomeTheme) { registry[id] = theme }

fun themeFor(id: ThemeId): HomeTheme = registry[id] ?: PlainTheme
