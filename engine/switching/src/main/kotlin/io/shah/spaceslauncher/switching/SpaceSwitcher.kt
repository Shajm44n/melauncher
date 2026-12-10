package io.shah.spaceslauncher.switching

import io.shah.spaceslauncher.model.LauncherConfig
import io.shah.spaceslauncher.model.Space

class LastSpaceException : IllegalStateException("Keep at least one Space")

/** Pure state transitions for the current Space. Stage 3 adds rule-driven switching here. */
object SpaceSwitcher {

    /** The current Space; a stale id falls back to the home Space, then the first Space. */
    fun current(c: LauncherConfig): Space =
        c.spaces.firstOrNull { it.id == c.currentId }
            ?: c.spaces.firstOrNull { it.id == c.homeSpaceId }
            ?: c.spaces.first()

    fun select(c: LauncherConfig, id: String): LauncherConfig =
        if (c.spaces.none { it.id == id } || c.currentId == id) c else c.copy(currentId = id)

    fun next(c: LauncherConfig): LauncherConfig = step(c, +1)

    fun previous(c: LauncherConfig): LauncherConfig = step(c, -1)

    private fun step(c: LauncherConfig, by: Int): LauncherConfig {
        val i = c.spaces.indexOf(current(c))
        val n = c.spaces.size
        return c.copy(currentId = c.spaces[((i + by) % n + n) % n].id)
    }

    fun delete(c: LauncherConfig, id: String): LauncherConfig {
        if (c.spaces.none { it.id == id }) return c
        if (c.spaces.size == 1) throw LastSpaceException()
        val remaining = c.spaces.filterNot { it.id == id }
        val home = c.homeSpaceId.takeIf { h -> remaining.any { it.id == h } } ?: remaining.first().id
        val current = c.currentId.takeIf { cur -> remaining.any { it.id == cur } } ?: home
        return c.copy(spaces = remaining, homeSpaceId = home, currentId = current, rules = c.rules.filterNot { it.spaceId == id })
    }
}
