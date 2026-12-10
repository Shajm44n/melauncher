package io.shah.spaceslauncher.system

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import io.shah.spaceslauncher.HomeActivity
import io.shah.spaceslauncher.R
import io.shah.spaceslauncher.model.LauncherConfig
import io.shah.spaceslauncher.switching.SpaceSwitcher

/** Long-press the app icon (in another launcher, or in Samsung's routines) to jump to a Space. */
object SpaceShortcuts {
    const val MAX = 4

    fun publish(context: Context, config: LauncherConfig) {
        val sm = context.getSystemService(ShortcutManager::class.java) ?: return
        val current = SpaceSwitcher.current(config)
        val ordered = (listOf(current) + config.spaces.filter { it.id != current.id }).take(MAX)
        val shortcuts = ordered.mapIndexed { rank, space ->
            ShortcutInfo.Builder(context, space.id)
                .setShortLabel(space.name)
                .setLongLabel("Switch to ${space.name}")
                .setIcon(Icon.createWithResource(context, R.drawable.ic_space))
                .setRank(rank)
                .setIntent(
                    Intent(SwitchSpaceReceiver.ACTION).setClass(context, HomeActivity::class.java)
                        .putExtra(SwitchSpaceReceiver.EXTRA_ID, space.id),
                )
                .build()
        }
        runCatching { sm.dynamicShortcuts = shortcuts }
    }
}
