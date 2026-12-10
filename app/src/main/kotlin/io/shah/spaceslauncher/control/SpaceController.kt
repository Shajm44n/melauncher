package io.shah.spaceslauncher.control

import io.shah.spaceslauncher.data.ConfigRepository
import io.shah.spaceslauncher.effects.SpaceEffects
import io.shah.spaceslauncher.model.UsageLearner
import io.shah.spaceslauncher.model.LauncherConfig
import io.shah.spaceslauncher.switching.SpaceSwitcher
import io.shah.spaceslauncher.ui.HeldSummary
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** What a switch left behind for the home screen to show. */
data class SwitchOutcome(val held: HeldSummary?, val hint: String?)

/**
 * The one way to change Space, for the home screen, the tile, shortcuts and the intent:
 * leave old → persist → enter new, serialised so quick repeated switches each see the latest config.
 */
class SpaceController(
    private val store: ConfigRepository,
    private val effects: SpaceEffects,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val mutex = Mutex()
    private var enteredAt = clock()
    private val _outcomes = MutableSharedFlow<SwitchOutcome>(extraBufferCapacity = 8)
    val outcomes: SharedFlow<SwitchOutcome> = _outcomes

    suspend fun select(id: String) = switch { SpaceSwitcher.select(it, id) }
    suspend fun next() = switch(SpaceSwitcher::next)
    suspend fun previous() = switch(SpaceSwitcher::previous)

    /** Apply the current Space's effects without leaving another (after first run). */
    suspend fun enterCurrent(): SwitchOutcome? = mutex.withLock {
        val c = store.config.first() ?: return@withLock null
        val result = effects.onEnter(SpaceSwitcher.current(c))
        enteredAt = clock()
        store.update { it.copy(enteredAtMs = enteredAt) }
        SwitchOutcome(null, result.hint).also { _outcomes.tryEmit(it) }
    }

    /** The current Space was edited, deleted or replaced by an import: apply its effects again. */
    suspend fun reapplyCurrent() = mutex.withLock {
        val c = store.config.first() ?: return@withLock
        val result = effects.onChanged(SpaceSwitcher.current(c))
        if (result.hint != null) _outcomes.tryEmit(SwitchOutcome(null, result.hint))
    }

    /** Null when nothing changed. */
    suspend fun switch(transform: (LauncherConfig) -> LauncherConfig): SwitchOutcome? = mutex.withLock {
        val c = store.config.first() ?: return@withLock null
        val next = transform(c)
        val old = SpaceSwitcher.current(c)
        val new = SpaceSwitcher.current(next)
        if (old.id == new.id) return@withLock null
        val held = effects.onLeave(old, c.enteredAtMs.takeIf { it > 0 } ?: enteredAt)
        enteredAt = clock()
        // Only move currentId: anything saved while leaving (an edit, a hint flag) is kept.
        store.update { latest -> if (latest.spaces.any { it.id == new.id }) UsageLearner.logVisit(latest.copy(currentId = new.id, enteredAtMs = enteredAt, previousId = old.id), new.id, enteredAt) else latest }
        val result = effects.onEnter(new)
        SwitchOutcome(held, result.hint).also { _outcomes.tryEmit(it) }
    }
}
