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
    const val EXTRA_TOKEN = "token"


    /**
     * The Space a shortcut intent asks for, or null. HomeActivity is exported, so any app could send it
     * SWITCH_SPACE; only intents carrying this install's secret token (only in our own shortcuts) count.
     */
    fun spaceIdFrom(intent: Intent, token: String): String? {
        if (intent.action != SwitchSpaceReceiver.ACTION || token.isEmpty()) return null
        // Reopened from Recents: the switch already happened; don't switch again.
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return null
        if (intent.getStringExtra(EXTRA_TOKEN) != token) return null
        return intent.getStringExtra(SwitchSpaceReceiver.EXTRA_ID)
    }

    fun publish(context: Context, config: LauncherConfig, token: String) { runCatching { publishOrThrow(context, config, token) } }

    private fun publishOrThrow(context: Context, config: LauncherConfig, token: String) {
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
                        .putExtra(SwitchSpaceReceiver.EXTRA_ID, space.id)
                        .putExtra(EXTRA_TOKEN, token),
                )
                .build()
        }
        sm.dynamicShortcuts = shortcuts
    }
}
