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
            if (!prefs.contains(PREV)) {
                // Remember the user's own filter and policy: on Android 10–14 setting a policy replaces theirs.
                val p: Policy? = runCatching { nm.notificationPolicy }.getOrNull()
                prefs.edit().putInt(PREV, nm.currentInterruptionFilter).apply {
                    if (p != null) putInt(P_CAT, p.priorityCategories).putInt(P_CALLS, p.priorityCallSenders).putInt(P_MSGS, p.priorityMessageSenders)
                }.commit()
            }
            nm.notificationPolicy = policyFor(rule)
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
            prefs.edit().putInt(OURS, NotificationManager.INTERRUPTION_FILTER_PRIORITY).commit() // written before DND changes, so a killed process still knows what to restore
            true
        }.getOrDefault(false)
    }

    /** True while we have DND state of the user's saved, to put back. */
    fun isHolding(): Boolean = prefs.contains(PREV)

    fun leave() {
        val prev = prefs.getInt(PREV, -1)
        val ours = prefs.getInt(OURS, -1)
        val policy = if (prefs.contains(P_CAT)) Policy(prefs.getInt(P_CAT, 0), prefs.getInt(P_CALLS, 0), prefs.getInt(P_MSGS, 0)) else null
        prefs.edit().remove(PREV).remove(OURS).remove(P_CAT).remove(P_CALLS).remove(P_MSGS).commit()
        if (prev < 0 || !hasAccess()) return
        runCatching { policy?.let { nm.notificationPolicy = it } }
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

    private companion object {
        const val PREV = "prevFilter"; const val OURS = "ourFilter"
        const val P_CAT = "prevPolicyCategories"; const val P_CALLS = "prevPolicyCalls"; const val P_MSGS = "prevPolicyMessages"
    }
}
