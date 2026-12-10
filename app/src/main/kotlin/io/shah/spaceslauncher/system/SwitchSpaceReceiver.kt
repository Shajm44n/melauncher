package io.shah.spaceslauncher.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.shah.spaceslauncher.App
import io.shah.spaceslauncher.control.SpaceController
import kotlinx.coroutines.launch

/** Switches Space from outside the app: `io.shah.spaceslauncher.action.SWITCH_SPACE` with `space_id`. */
class SwitchSpaceReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val container = (context.applicationContext as App).container
        val pending = goAsync()
        container.scope.launch {
            try { handle(container.controller, intent) } finally { pending?.finish() }
        }
    }

    companion object {
        const val ACTION = "io.shah.spaceslauncher.action.SWITCH_SPACE"
        const val EXTRA_ID = "space_id"

        /** Unknown ids and other actions do nothing. */
        suspend fun handle(controller: SpaceController, intent: Intent) {
            if (intent.action != ACTION) return
            val id = intent.getStringExtra(EXTRA_ID) ?: return
            controller.select(id)
        }
    }
}
