package io.shah.spaceslauncher.auto

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import io.shah.spaceslauncher.model.LauncherConfig
import io.shah.spaceslauncher.switching.RuleEngine
import java.time.ZoneId

/** Inexact alarms (allowed while idle) at the next rule change and at the heads-up time. No exact-alarm permission. */
class RuleAlarms(context: Context) {
    private val app = context.applicationContext
    private val am = app.getSystemService(AlarmManager::class.java)

    fun arm(c: LauncherConfig, nowMs: Long, zone: ZoneId) {
        val check = pi(RuleReceiver.ACTION_CHECK, CHECK_CODE)
        val heads = pi(RuleReceiver.ACTION_HEADS_UP, HEADS_UP_CODE)
        val focus = pi(RuleReceiver.ACTION_CHECK, FOCUS_CODE)
        am.cancel(check); am.cancel(heads); am.cancel(focus)
        io.shah.spaceslauncher.switching.SpaceSwitcher.focusEnd(c)?.takeIf { it > nowMs }?.let { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, it, focus) }
        RuleEngine.nextChange(c, nowMs, zone)?.let { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, it, check) }
        if (c.headsUpMinutes <= 0) return
        val (rule, start) = RuleEngine.nextStart(c, nowMs, zone) ?: return
        if (c.currentId == rule.spaceId) return
        val at = start - c.headsUpMinutes * 60_000L
        if (at > nowMs) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi(RuleReceiver.ACTION_HEADS_UP, HEADS_UP_CODE, rule.id))
    }

    private fun pi(action: String, code: Int, ruleId: String? = null): PendingIntent = PendingIntent.getBroadcast(
        app, code,
        Intent(action).setClass(app, RuleReceiver::class.java).apply { ruleId?.let { putExtra(RuleReceiver.EXTRA_RULE, it) } },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private companion object { const val CHECK_CODE = 1; const val HEADS_UP_CODE = 2; const val FOCUS_CODE = 3 }
}
