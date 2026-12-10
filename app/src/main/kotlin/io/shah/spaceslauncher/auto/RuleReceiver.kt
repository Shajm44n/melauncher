package io.shah.spaceslauncher.auto

import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.shah.spaceslauncher.App
import kotlinx.coroutines.launch

/** Our own alarms and heads-up buttons (not exported: only our PendingIntents reach it). */
open class RuleReceiver : BroadcastReceiver() {
    protected open fun accepts(action: String?): Boolean = true

    override fun onReceive(context: Context, intent: Intent) {
        if (!accepts(intent.action)) return
        val c = (context.applicationContext as App).container
        val pending = goAsync()
        c.scope.launch {
            try { handle(intent, c.auto, c.devices, c.headsUp) } finally { pending.finish() }
        }
    }

    companion object {
        const val ACTION_CHECK = "io.shah.spaceslauncher.action.RULE_CHECK"
        const val ACTION_HEADS_UP = "io.shah.spaceslauncher.action.RULE_HEADS_UP"
        const val ACTION_SKIP = "io.shah.spaceslauncher.action.RULE_SKIP"
        const val ACTION_LATER = "io.shah.spaceslauncher.action.RULE_LATER"
        const val EXTRA_RULE = "rule_id"

        suspend fun handle(intent: Intent, auto: AutoSwitcher, devices: ConnectedDevices, headsUp: HeadsUp) {
            val rule = intent.getStringExtra(EXTRA_RULE)
            when (intent.action) {
                BluetoothDevice.ACTION_ACL_CONNECTED -> { device(intent)?.let(devices::add); auto.check() }
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> { device(intent)?.let(devices::remove); auto.check() }
                Intent.ACTION_BOOT_COMPLETED -> { devices.refresh(); auto.check() }
                ACTION_CHECK, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_MY_PACKAGE_REPLACED -> auto.check()
                ACTION_HEADS_UP -> { val c = auto.config() ?: return; if (rule != null && c.headsUpMinutes > 0) headsUp.show(c, rule, System.currentTimeMillis(), java.time.ZoneId.systemDefault(), headsUp.is24()) }
                ACTION_SKIP -> { headsUp.cancel(); rule?.let { auto.skipToday(it) } }
                ACTION_LATER -> { headsUp.cancel(); rule?.let { auto.later(it) } }
            }
        }

        @Suppress("DEPRECATION")
        private fun device(intent: Intent): String? =
            (intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE) as? BluetoothDevice)?.address
    }
}

/** System events (boot, clock, Bluetooth). Exported, so it takes only the system's protected broadcasts. */
class SystemEventReceiver : RuleReceiver() {
    override fun accepts(action: String?) = action in setOf(
        Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_MY_PACKAGE_REPLACED,
        BluetoothDevice.ACTION_ACL_CONNECTED, BluetoothDevice.ACTION_ACL_DISCONNECTED,
    )
}
