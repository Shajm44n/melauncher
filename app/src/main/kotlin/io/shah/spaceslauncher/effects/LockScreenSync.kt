package io.shah.spaceslauncher.effects

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import io.shah.spaceslauncher.model.Space
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Keeps the lock screen matching the current Space's home. Home's sky and photos follow the hour, but a wallpaper is a
 * still: so each time the screen goes off, the still is redrawn if the hour has moved on (the applier skips it otherwise).
 * Android only tells running apps about the screen going off; the launcher is nearly always running.
 */
class LockScreenSync(
    private val context: Context,
    private val current: suspend () -> Space?,
    private val refresh: suspend (Space) -> Unit,
    private val scope: CoroutineScope,
) {
    private var receiver: BroadcastReceiver? = null

    @Synchronized fun start() {
        if (receiver != null) return
        val r = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                scope.launch { current()?.let { runCatching { refresh(it) } } }
            }
        }
        // A system broadcast; NOT_EXPORTED is fine for it and keeps other apps from sending it to us.
        androidx.core.content.ContextCompat.registerReceiver(context, r, IntentFilter(Intent.ACTION_SCREEN_OFF), androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED)
        receiver = r
    }

    @Synchronized fun stop() {
        receiver?.let { runCatching { context.unregisterReceiver(it) } }
        receiver = null
    }
}
