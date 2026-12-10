package io.shah.spaceslauncher.effects

import android.app.NotificationManager
import android.app.NotificationManager.Policy
import android.content.Context
import android.content.Intent
import android.provider.Settings
import io.shah.spaceslauncher.model.QuietRule

/**
 * Do Not Disturb for quiet Spaces. Remembers the filter it replaced and puts it back on leave,
 * unless the user changed DND by hand meanwhile.
 */
class QuietNotifications(context: Context) {
    private val nm = context.getSystemService(NotificationManager::class.java)
    private val prefs = context.getSharedPreferences("fx", Context.MODE_PRIVATE)

    fun hasAccess(): Boolean = nm.isNotificationPolicyAccessGranted

    fun requestAccessIntent(): Intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)

    /** True when DND is now on for this rule. */
    fun enter(rule: QuietRule): Boolean {
        if (!hasAccess()) return false
        return runCatching {
            if (!prefs.contains(PREV)) prefs.edit().putInt(PREV, nm.currentInterruptionFilter).apply()
            nm.notificationPolicy = policyFor(rule)
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
            prefs.edit().putInt(OURS, NotificationManager.INTERRUPTION_FILTER_PRIORITY).apply()
            true
        }.getOrDefault(false)
    }

    fun leave() {
        val prev = prefs.getInt(PREV, -1)
        val ours = prefs.getInt(OURS, -1)
        prefs.edit().remove(PREV).remove(OURS).apply()
        if (prev < 0 || !hasAccess()) return
        runCatching { if (nm.currentInterruptionFilter == ours) nm.setInterruptionFilter(prev) }
    }

    private fun policyFor(rule: QuietRule): Policy {
        var categories = Policy.PRIORITY_CATEGORY_ALARMS
        var senders = Policy.PRIORITY_SENDERS_STARRED
        when (rule.allow) {
            QuietRule.Allow.NONE -> Unit
            QuietRule.Allow.STARRED -> categories = categories or Policy.PRIORITY_CATEGORY_CALLS or Policy.PRIORITY_CATEGORY_MESSAGES or Policy.PRIORITY_CATEGORY_REPEAT_CALLERS
            QuietRule.Allow.REPEAT_CALLERS -> { categories = categories or Policy.PRIORITY_CATEGORY_REPEAT_CALLERS; senders = Policy.PRIORITY_SENDERS_ANY }
        }
        return Policy(categories, senders, senders)
    }

    private companion object { const val PREV = "prevFilter"; const val OURS = "ourFilter" }
}
