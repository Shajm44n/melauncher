package io.shah.spaceslauncher.lock

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent

/**
 * Locks the phone when you double-tap empty home. It asks for no events and reads nothing on screen:
 * its only use is the lock-screen action (Android 9+), which keeps fingerprint and face unlock working,
 * unlike device admin's lockNow.
 */
class LockService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    public override fun onServiceConnected() { instance = this }

    override fun onUnbind(intent: Intent?): Boolean {
        if (instance === this) instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    companion object {
        @Volatile var instance: LockService? = null

        /** Locks the screen; false when the service isn't turned on. */
        fun lock(): Boolean = instance?.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN) ?: false

        /** The service is turned on in Accessibility settings. */
        fun isOn(context: Context): Boolean {
            if (instance != null) return true
            val on = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
            val me = android.content.ComponentName(context, LockService::class.java)
            return on.split(':').any { android.content.ComponentName.unflattenFromString(it) == me }
        }

        fun settingsIntent() = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
