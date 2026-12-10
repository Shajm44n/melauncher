package io.shah.spaceslauncher.learn

import io.shah.spaceslauncher.model.LauncherConfig
import io.shah.spaceslauncher.model.Suggestion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/** What the learner has to say: whether it may read app use at all, and its suggestions. */
data class Tips(val access: Boolean, val list: List<Suggestion>)

/**
 * The latest suggestions, shared by Settings and the Space picker. Worked out at most every six
 * hours (reading a week of app use takes a moment), or at once when [refresh] is forced.
 */
class Suggestions(
    private val clock: () -> Long = System::currentTimeMillis,
    private val compute: suspend (LauncherConfig) -> Tips,
) {
    private val _state = MutableStateFlow<Tips?>(null)
    val state: StateFlow<Tips?> = _state
    private var lastAt = 0L

    suspend fun refresh(config: LauncherConfig, force: Boolean = false) {
        if (!force && _state.value?.access == true && clock() - lastAt < EVERY_MS) return
        lastAt = clock()
        _state.value = compute(config)
    }

    /** Takes a suggestion off the list once applied or dismissed. */
    fun drop(id: String) = _state.update { t -> t?.copy(list = t.list.filterNot { it.id == id }) }

    private companion object {
        const val EVERY_MS = 6L * 60 * 60 * 1000
    }
}
