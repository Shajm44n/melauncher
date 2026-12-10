package io.shah.spaceslauncher.effects

import io.shah.spaceslauncher.model.Space
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import io.shah.spaceslauncher.ui.HeldSummary

/** The real effects: wallpaper first, then Do Not Disturb. Failures become hints, never crashes. */
class DeviceSpaceEffects(
    private val wallpaper: WallpaperApplier,
    private val quiet: QuietNotifications,
    private val clock: () -> Long = System::currentTimeMillis,
    /** Null: write the wallpaper inline (tests). Otherwise in the background, latest switch wins. */
    private val wallpaperScope: CoroutineScope? = null,
    /** Apps (by name) whose notifications arrived since a time, most first; empty without notification access. */
    private val heldApps: (Long) -> List<Pair<String, Int>> = { emptyList() },
    /** Ring mode and ringtone per Space; null leaves sound alone. */
    private val sound: SoundEffects? = null,
) : SpaceEffects {
    private var wallpaperJob: Job? = null
    /** Spaces whose "allow access" hint was already shown in this run, so it isn't repeated on every entry. */
    private val hinted = mutableSetOf<String>()

    override suspend fun onEnter(space: Space): EffectResult {
        val scope = wallpaperScope
        if (scope == null) runCatching { wallpaper.apply(space) }
        else synchronized(this) {
            // Writing a wallpaper takes a second or two; don't make the next switch wait for it.
            wallpaperJob?.cancel()
            wallpaperJob = scope.launch { runCatching { wallpaper.apply(space) } }
        }
        val quietResult = applyQuiet(space)
        val toneHint = sound?.enter(space.sound)?.takeIf { hinted.add("sound:" + space.id) }
        return EffectResult(quietResult.hint ?: toneHint)
    }

    override suspend fun onChanged(space: Space): EffectResult {
        sound?.leave() // the Space's sound may have changed: start from what the phone had
        return onEnter(space)
    }

    private fun applyQuiet(space: Space): EffectResult {
        if (!space.quiet.enabled) {
            if (quiet.isHolding()) quiet.leave() // quiet was just switched off for the current Space
            return EffectResult()
        }
        if (!quiet.hasAccess()) {
            return EffectResult(if (hinted.add(space.id)) "Allow Do Not Disturb access to keep ${space.name} quiet" else null)
        }
        quiet.enter(space.quiet)
        return EffectResult()
    }

    override suspend fun onLeave(space: Space, enteredAtMs: Long): HeldSummary? {
        // Put DND back whenever we hold it, even if the Space was edited to no longer be quiet.
        sound?.leave()
        val held = quiet.isHolding()
        if (held) quiet.leave()
        val minutes = ((clock() - enteredAtMs) / 60_000).toInt()
        return if (held && minutes >= 10) HeldSummary(space.name, minutes, heldApps(enteredAtMs).take(3)) else null
    }
}
