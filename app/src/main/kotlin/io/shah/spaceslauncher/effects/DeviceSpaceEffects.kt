package io.shah.spaceslauncher.effects

import io.shah.spaceslauncher.model.Space
import io.shah.spaceslauncher.ui.HeldSummary

/** The real effects: wallpaper first, then Do Not Disturb. Failures become hints, never crashes. */
class DeviceSpaceEffects(
    private val wallpaper: WallpaperApplier,
    private val quiet: QuietNotifications,
    private val clock: () -> Long = System::currentTimeMillis,
) : SpaceEffects {
    override suspend fun onEnter(space: Space): EffectResult {
        runCatching { wallpaper.apply(space) }
        if (!space.quiet.enabled) return EffectResult()
        if (!quiet.hasAccess()) return EffectResult("Allow Do Not Disturb access to keep ${space.name} quiet")
        quiet.enter(space.quiet)
        return EffectResult()
    }

    override suspend fun onLeave(space: Space, enteredAtMs: Long): HeldSummary? {
        if (!space.quiet.enabled) return null
        val wasQuiet = quiet.hasAccess()
        quiet.leave()
        val minutes = ((clock() - enteredAtMs) / 60_000).toInt()
        return if (wasQuiet && minutes >= 10) HeldSummary(space.name, minutes) else null
    }
}
