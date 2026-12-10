package io.shah.spaceslauncher.effects

import android.content.Context
import android.media.AudioManager
import android.media.RingtoneManager
import android.net.Uri
import android.provider.Settings
import io.shah.spaceslauncher.model.SoundMode
import io.shah.spaceslauncher.model.SoundRule

/**
 * A Space's ring mode and ringtone. What the phone had before is saved on entering and put back on leaving,
 * and survives a restart of the launcher (saved in prefs).
 */
class SoundEffects(
    context: Context,
    private val canWrite: () -> Boolean = { Settings.System.canWrite(context.applicationContext) },
    private val getRingtone: () -> String? = { RingtoneManager.getActualDefaultRingtoneUri(context.applicationContext, RingtoneManager.TYPE_RINGTONE)?.toString() },
    private val setRingtone: (String?) -> Unit = { RingtoneManager.setActualDefaultRingtoneUri(context.applicationContext, RingtoneManager.TYPE_RINGTONE, it?.let(Uri::parse)) },
    setRinger: ((Int) -> Unit)? = null,
) {
    private val audio = context.applicationContext.getSystemService(AudioManager::class.java)
    private val setRinger: (Int) -> Unit = setRinger ?: { audio.ringerMode = it }
    private val prefs = context.applicationContext.getSharedPreferences("sound", Context.MODE_PRIVATE)

    /** Applies [rule]; returns a hint when a permission is missing (nothing else changes then). */
    fun enter(rule: SoundRule): String? {
        var hint: String? = null
        if (rule.mode != SoundMode.KEEP) {
            val mode = when (rule.mode) { SoundMode.RING -> AudioManager.RINGER_MODE_NORMAL; SoundMode.VIBRATE -> AudioManager.RINGER_MODE_VIBRATE; else -> AudioManager.RINGER_MODE_SILENT }
            val before = audio.ringerMode
            // Changing to or from silent needs Do Not Disturb access on Android 7+.
            val set = runCatching { setRinger(mode) }
            if (set.isSuccess && !prefs.contains(PREV_MODE)) prefs.edit().putInt(PREV_MODE, before).commit()
            if (set.isFailure) hint = DND_HINT
        }
        if (rule.ringtone != null) {
            if (!canWrite()) hint = hint ?: WRITE_SETTINGS_HINT
            else {
                val before = getRingtone()
                if (runCatching { setRingtone(rule.ringtone) }.isSuccess && !prefs.contains(PREV_TONE)) prefs.edit().putString(PREV_TONE, before ?: NONE).commit()
            }
        }
        return hint
    }

    /** Puts back what was there before the first Space that changed it. */
    fun leave() {
        if (prefs.contains(PREV_MODE)) runCatching { audio.ringerMode = prefs.getInt(PREV_MODE, AudioManager.RINGER_MODE_NORMAL) }
        if (prefs.contains(PREV_TONE) && canWrite()) runCatching { setRingtone(prefs.getString(PREV_TONE, null)?.takeIf { it != NONE }) }
        prefs.edit().remove(PREV_MODE).apply { if (canWrite()) remove(PREV_TONE) }.commit()
    }

    companion object {
        const val DND_HINT = "Allow Do Not Disturb access so this Space can change the ringer"
        const val WRITE_SETTINGS_HINT = "Allow \"Modify system settings\" for this Space's ringtone"
        private const val PREV_MODE = "prevMode"
        private const val PREV_TONE = "prevTone"
        private const val NONE = "-"
    }
}
