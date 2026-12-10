package io.shah.spaceslauncher.auto

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import io.shah.spaceslauncher.R
import io.shah.spaceslauncher.model.LauncherConfig
import io.shah.spaceslauncher.switching.RuleEngine

/** The quiet notification before a scheduled switch: "Work in 5 min", with Skip today and Later (15 min). */
class HeadsUp(context: Context) {
    private val app = context.applicationContext
    private val nm = app.getSystemService(NotificationManager::class.java)

    fun show(c: LauncherConfig, ruleId: String, minutes: Int) {
        val rule = c.rules.firstOrNull { it.id == ruleId } ?: return
        val space = c.spaces.firstOrNull { it.id == rule.spaceId } ?: return
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Space switches", NotificationManager.IMPORTANCE_LOW))
        val n = Notification.Builder(app, CHANNEL)
            .setSmallIcon(R.drawable.ic_space)
            .setContentTitle("${space.name} in $minutes min")
            .setContentText(RuleEngine.describe(rule))
            .setTimeoutAfter(minutes * 60_000L + 60_000L)
            .addAction(action("Skip today", RuleReceiver.ACTION_SKIP, ruleId, 10))
            .addAction(action("Later (${RuleEngine.LATER_MINUTES} min)", RuleReceiver.ACTION_LATER, ruleId, 11))
            .build()
        runCatching { nm.notify(ID, n) } // Without notification permission nothing shows; the switch still happens.
    }

    fun cancel() = nm.cancel(ID)

    private fun action(title: String, act: String, ruleId: String, code: Int): Notification.Action {
        val pi = PendingIntent.getBroadcast(
            app, code, Intent(act).setClass(app, RuleReceiver::class.java).putExtra(RuleReceiver.EXTRA_RULE, ruleId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Action.Builder(null, title, pi).build()
    }

    companion object {
        const val CHANNEL = "switching"
        const val ID = 4100
    }
}
