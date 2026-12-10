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

    fun is24(): Boolean = android.text.format.DateFormat.is24HourFormat(app)

    /**
     * "Switching to Work at 9:00 · In 5 min". Works out the time left now (alarms can be late), and says nothing once
     * the start has passed or when the user is already in that Space.
     */
    fun show(c: LauncherConfig, ruleId: String, nowMs: Long, zone: java.time.ZoneId, is24: Boolean) {
        val rule = c.rules.firstOrNull { it.id == ruleId } ?: return
        val space = c.spaces.firstOrNull { it.id == rule.spaceId } ?: return
        if (c.currentId == space.id) return
        val (next, start) = RuleEngine.nextStart(c, nowMs, zone)?.takeIf { it.first.id == ruleId } ?: return
        val minutes = ((start - nowMs + 59_999) / 60_000).toInt()
        if (minutes <= 0 || minutes > maxOf(c.headsUpMinutes, 1)) return
        val at = java.time.Instant.ofEpochMilli(start).atZone(zone)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Space switches", NotificationManager.IMPORTANCE_LOW))
        val n = Notification.Builder(app, CHANNEL)
            .setSmallIcon(R.drawable.ic_space)
            .setContentTitle("Switching to ${space.name} at ${io.shah.spaceslauncher.ui.common.timeText(at.hour * 60 + at.minute, is24)}")
            .setContentText("In $minutes min · ${RuleEngine.describe(next)}")
            .setTimeoutAfter(start - nowMs + 60_000L)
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
