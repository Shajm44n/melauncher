package io.shah.spaceslauncher

import android.content.Context
import io.shah.spaceslauncher.apps.AppCatalog
import io.shah.spaceslauncher.apps.IconLoader
import io.shah.spaceslauncher.apps.InstalledApp
import io.shah.spaceslauncher.apps.LauncherAppsSource
import io.shah.spaceslauncher.apps.RoleResolver
import io.shah.spaceslauncher.data.ConfigStore
import io.shah.spaceslauncher.effects.EffectResult
import io.shah.spaceslauncher.effects.SpaceEffects
import io.shah.spaceslauncher.model.Role
import io.shah.spaceslauncher.model.Space
import io.shah.spaceslauncher.ui.HeldSummary

/** Hand-wired dependencies, one per process. */
class AppContainer(context: Context) {
    private val app = context.applicationContext
    val store = ConfigStore(app)
    val catalog = AppCatalog(LauncherAppsSource(app))
    val roles = RoleResolver(app, catalog)

    @Volatile private var roleCache: Pair<List<InstalledApp>, Map<String, Role>>? = null

    /** Which role (if any) an app fills, for its line glyph. Recomputed when apps change. */
    fun roleOf(app: InstalledApp): Role? {
        val apps = catalog.apps.value
        val cached = roleCache?.takeIf { it.first === apps }?.second
        val map = cached ?: Role.entries.mapNotNull { r -> roles.appFor(r)?.let { it.ref.pkg to r } }.toMap()
            .also { roleCache = apps to it }
        return map[app.ref.pkg]
    }

    val icons = IconLoader.forDevice(app, ::roleOf)

    var effects: SpaceEffects = object : SpaceEffects {
        override suspend fun onEnter(space: Space) = EffectResult()
        override suspend fun onLeave(space: Space, enteredAtMs: Long): HeldSummary? = null
    }
}
