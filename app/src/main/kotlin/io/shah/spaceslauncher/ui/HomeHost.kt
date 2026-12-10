package io.shah.spaceslauncher.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.shah.spaceslauncher.model.access
import io.shah.spaceslauncher.ui.common.threeFingerSwipe
import io.shah.spaceslauncher.ui.common.HeldCard
import io.shah.spaceslauncher.ui.common.HintBar
import io.shah.spaceslauncher.ui.common.PauseOverlay
import io.shah.spaceslauncher.ui.common.SpacePicker
import io.shah.spaceslauncher.ui.theme.themeFor

/** The current Space's theme, with the shared overlays on top. */
@Composable
fun HomeHost(state: HomeUiState, actions: HomeActions, modifier: Modifier = Modifier) {
    val theme = themeFor(state.space.theme)
    val tokens = theme.tokensFor(state.space)
    val swipeOn = state.threeFingerSwipe && !state.drawerOpen && !state.pickerOpen && state.pause == null
    Box(modifier.fillMaxSize().threeFingerSwipe(swipeOn, actions::onNextSpace, actions::onPreviousSpace)) {
        androidx.compose.runtime.CompositionLocalProvider(io.shah.spaceslauncher.ui.common.LocalBadges provides state.badges, io.shah.spaceslauncher.ui.common.LocalIconPack provides state.space.iconPack) {
            // The theme draws home; the Space's own style draws its app list on top.
            // Only the drawer slides over home; the other styles take the whole screen.
            val overHome = state.space.access == io.shah.spaceslauncher.model.AppAccess.DRAWER
            if (!state.drawerOpen || overHome) theme.Home(state.copy(drawerOpen = false), actions)
            if (state.drawerOpen) io.shah.spaceslauncher.ui.access.AppAccessView(state, actions, tokens)
        }
        // The column takes the status bar's inset once, so the cards inside don't each add it.
        androidx.compose.foundation.layout.Column(Modifier.align(Alignment.TopCenter).statusBarsPadding()) {
            state.banner?.let { io.shah.spaceslauncher.ui.common.SwitchBanner(it, tokens, actions::onUndoSwitch, actions::onDismissBanner) }
            state.held?.let { HeldCard(it, tokens, actions::onDismissHeld) }
        }
        state.hint?.let { HintBar(it, tokens, actions::onDismissHint, Modifier.align(Alignment.BottomCenter)) }
        if (state.pickerOpen) {
            SpacePicker(
                state.spaces, state.space.id, tokens,
                onSelect = actions::onSelectSpace, onEdit = actions::onEditSpace,
                onSettings = actions::onOpenSettings, onDismiss = actions::onClosePicker,
                suggestions = state.suggestionCount,
            )
        }
        state.pause?.let { PauseOverlay(it, state.space.pauseSeconds, tokens, actions::onPauseCancel, actions::onPauseOpenNow) }
    }
}
