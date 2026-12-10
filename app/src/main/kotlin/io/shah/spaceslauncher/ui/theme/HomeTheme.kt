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

    /** A Space may tint its theme (Sleep warms Black text). */
    fun tokensFor(space: io.shah.spaceslauncher.model.Space): ThemeTokens = tokens

    @Composable
    fun Home(state: HomeUiState, actions: HomeActions)
}

fun themeFor(id: ThemeId): HomeTheme = when (id) {
    ThemeId.GLASS -> io.shah.spaceslauncher.ui.theme.glass.GlassTheme
    ThemeId.BLACK -> io.shah.spaceslauncher.ui.theme.black.BlackTheme
    ThemeId.MONO -> io.shah.spaceslauncher.ui.theme.mono.MonoTheme
    ThemeId.ART -> io.shah.spaceslauncher.ui.theme.art.ArtTheme
    ThemeId.NIGHT -> io.shah.spaceslauncher.ui.theme.night.NightTheme
    ThemeId.FROST -> io.shah.spaceslauncher.ui.theme.frost.FrostTheme
    ThemeId.HEARTH -> io.shah.spaceslauncher.ui.theme.hearth.HearthTheme
}

/** The name people see for a theme. */
val ThemeId.displayName: String
    get() = when (this) {
        ThemeId.GLASS -> "Glass"
        ThemeId.BLACK -> "Black text"
        ThemeId.MONO -> "Monochrome icons"
        ThemeId.ART -> "Art + clock"
        ThemeId.NIGHT -> "Night"
        ThemeId.FROST -> "Frosted"
        ThemeId.HEARTH -> "Hearth"
    }
