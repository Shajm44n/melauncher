package io.shah.spaceslauncher.effects

import io.shah.spaceslauncher.model.Space
import io.shah.spaceslauncher.ui.HeldSummary

/** What a hint line should say after entering a Space, if anything. */
data class EffectResult(val hint: String? = null)

/** Side effects of changing Space: wallpaper, quiet notifications, the "held" summary. */
interface SpaceEffects {
    suspend fun onEnter(space: Space): EffectResult
    suspend fun onLeave(space: Space, enteredAtMs: Long): HeldSummary?

    /** The current Space's look or quiet settings were edited, or a backup replaced it: apply it again. */
    suspend fun onChanged(space: Space): EffectResult = EffectResult()
}
