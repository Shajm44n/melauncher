package io.shah.spaceslauncher.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.blur
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.shah.spaceslauncher.model.access
import io.shah.spaceslauncher.ui.common.fingerSwipe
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
    val lockOn = state.doubleTapLock && !state.drawerOpen && !state.pickerOpen && state.pause == null
    Box(
        modifier.fillMaxSize()
            .fingerSwipe(state.swipeFingers, swipeOn, actions::onNextSpace, actions::onPreviousSpace)
            // Only taps nothing else took: apps, the Space name and search keep their own taps.
            .then(if (lockOn) Modifier.pointerInput(Unit) { detectTapGestures(onDoubleTap = { actions.onDoubleTapHome() }) } else Modifier),
    ) {
        // The banner and held card sit above home and push it down, so they never cover the Space's name or search.
        val cards = state.banner != null || state.held != null
        Column(Modifier.fillMaxSize()) {
            if (cards) {
                // The column takes the status bar's inset once, so the cards inside don't each add it.
                Column(Modifier.fillMaxWidth().statusBarsPadding()) {
                    state.banner?.let { io.shah.spaceslauncher.ui.common.SwitchBanner(it, tokens, actions::onUndoSwitch, actions::onDismissBanner) }
                    state.held?.let { HeldCard(it, tokens, actions::onDismissHeld) }
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth().then(if (cards) Modifier.consumeWindowInsets(WindowInsets.statusBars) else Modifier)) {
                androidx.compose.runtime.CompositionLocalProvider(io.shah.spaceslauncher.ui.common.LocalBadges provides state.badges, io.shah.spaceslauncher.ui.common.LocalIconPack provides state.space.iconPack) {
                    // The theme draws home; the Space's own style draws its app list on top.
                    // The drawer slides over home and Glass frosts it; the other styles take the whole screen.
                    val access = state.space.access
                    val overHome = access == io.shah.spaceslauncher.model.AppAccess.DRAWER || access == io.shah.spaceslauncher.model.AppAccess.GLASS
                    val frosted = state.drawerOpen && access == io.shah.spaceslauncher.model.AppAccess.GLASS
                    if (!state.drawerOpen || overHome) {
                        // Blur needs Android 12; before that the glass view's own tint does the frosting.
                        Box(if (frosted) Modifier.fillMaxSize().testTag("glass-backdrop").blur(28.dp) else Modifier.fillMaxSize()) {
                            theme.Home(state.copy(drawerOpen = false), actions)
                        }
                    }
                    if (state.drawerOpen) io.shah.spaceslauncher.ui.access.AppAccessView(state, actions, tokens)
                }
            }
        }
        state.hint?.let { HintBar(it, tokens, actions::onDismissHint, Modifier.align(Alignment.BottomCenter)) }
        if (state.pickerOpen) {
            SpacePicker(
                state.spaces, state.space.id, tokens,
                onSelect = actions::onSelectSpace, onEdit = actions::onEditSpace,
                onSettings = actions::onOpenSettings, onDismiss = actions::onClosePicker,
                suggestions = state.suggestionCount, live = state.liveBackgrounds,
            )
        }
        state.pause?.let { PauseOverlay(it, state.space.pauseSeconds, tokens, actions::onPauseCancel, actions::onPauseOpenNow) }
    }
}
