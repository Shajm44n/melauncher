package io.shah.spaceslauncher.ui

import io.shah.spaceslauncher.apps.InstalledApp
import io.shah.spaceslauncher.apps.RoleLookup
import io.shah.spaceslauncher.data.ConfigRepository
import io.shah.spaceslauncher.effects.EffectResult
import io.shah.spaceslauncher.effects.SpaceEffects
import io.shah.spaceslauncher.model.LauncherConfig
import io.shah.spaceslauncher.model.Role
import io.shah.spaceslauncher.model.RoleGroup
import io.shah.spaceslauncher.model.Space
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class FakeConfigRepository(initial: LauncherConfig?) : ConfigRepository {
    private val state = MutableStateFlow(initial)
    override val config: StateFlow<LauncherConfig?> = state
    override suspend fun update(transform: (LauncherConfig) -> LauncherConfig) { state.value = state.value?.let(transform) }
    override suspend fun replace(config: LauncherConfig) { state.value = config }
}

class FakeRoles(
    private val byRole: Map<Role, InstalledApp> = emptyMap(),
    private val groups: Map<RoleGroup, Set<String>> = emptyMap(),
) : RoleLookup {
    override fun appFor(role: Role) = byRole[role]
    override fun packagesFor(group: RoleGroup) = groups[group].orEmpty()
}

class FakeEffects : SpaceEffects {
    val log = mutableListOf<String>()
    var hint: String? = null
    var held: HeldSummary? = null
    val enteredAts = mutableListOf<Long>()
    var onLeaveHook: suspend () -> Unit = {}
    override suspend fun onEnter(space: Space): EffectResult { log += "enter:${space.id}"; return EffectResult(hint) }
    override suspend fun onLeave(space: Space, enteredAtMs: Long): HeldSummary? {
        log += "leave:${space.id}"; enteredAts += enteredAtMs; onLeaveHook(); return held
    }
}
