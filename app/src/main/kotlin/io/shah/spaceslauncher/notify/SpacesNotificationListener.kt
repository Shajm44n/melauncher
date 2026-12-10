package io.shah.spaceslauncher.notify

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import io.shah.spaceslauncher.App

/** Passes the phone's notifications to [NotificationHub] for the home feed, badges and the missed summary. */
class SpacesNotificationListener : NotificationListenerService() {
    private val hub get() = (application as App).container.notes

    override fun onListenerConnected() {
        hub.setConnected(true)
        val list = runCatching { activeNotifications?.toList().orEmpty() }.getOrDefault(emptyList()).filter(::shows)
        hub.replaceAll(list.map(::toNote), list.mapNotNull { sbn -> sbn.notification.contentIntent?.let { sbn.key to it } }.toMap())
    }

    override fun onListenerDisconnected() = hub.setConnected(false)

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (shows(sbn)) hub.posted(toNote(sbn), sbn.notification.contentIntent)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) = hub.removed(sbn.key)

    /** Messages and alerts, not ongoing ones (music, navigation, downloads), group headers or our own. */
    private fun shows(sbn: StatusBarNotification): Boolean {
        val n = sbn.notification
        return sbn.packageName != packageName && !sbn.isOngoing &&
            n.flags and Notification.FLAG_GROUP_SUMMARY == 0 && n.flags and Notification.FLAG_FOREGROUND_SERVICE == 0
    }

    private fun toNote(sbn: StatusBarNotification): Note {
        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = (extras.getCharSequence(Notification.EXTRA_TEXT) ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT))?.toString().orEmpty()
        return Note(sbn.key, sbn.packageName, title, text, sbn.postTime)
    }

    companion object {
        fun hasAccess(context: Context): Boolean {
            val me = ComponentName(context, SpacesNotificationListener::class.java).flattenToString()
            return Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")?.split(':')?.contains(me) == true
        }

        fun requestAccessIntent() = android.content.Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    }
}
