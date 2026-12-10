package io.shah.spaceslauncher.effects

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import androidx.test.core.app.ApplicationProvider
import io.shah.spaceslauncher.model.SoundMode
import io.shah.spaceslauncher.model.SoundRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class SoundEffectsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val audio = context.getSystemService(AudioManager::class.java)
    private var ringtone: String? = "content://tone/old"
    private var canWrite = false
    private val sound = SoundEffects(context, canWrite = { canWrite }, getRingtone = { ringtone }, setRingtone = { ringtone = it })

    @Before fun setUp() {
        shadowOf(context.getSystemService(NotificationManager::class.java)).setNotificationPolicyAccessGranted(true)
        audio.ringerMode = AudioManager.RINGER_MODE_NORMAL
    }

    @Test fun enterSetsModeLeaveRestores() {
        assertNull(sound.enter(SoundRule(SoundMode.VIBRATE)))
        assertEquals(AudioManager.RINGER_MODE_VIBRATE, audio.ringerMode)
        sound.leave()
        assertEquals(AudioManager.RINGER_MODE_NORMAL, audio.ringerMode)
    }

    @Test fun switchingBetweenSoundSpacesRestoresTheFirstMode() {
        sound.enter(SoundRule(SoundMode.VIBRATE))
        sound.leave(); sound.enter(SoundRule(SoundMode.SILENT))
        sound.leave()
        assertEquals(AudioManager.RINGER_MODE_NORMAL, audio.ringerMode)
    }

    @Test fun silentWithoutDndAccessSaysSo() {
        val denied = SoundEffects(context, canWrite = { true }, getRingtone = { ringtone }, setRingtone = { ringtone = it },
            setRinger = { throw SecurityException("Not allowed to change Do Not Disturb state") })
        assertEquals(SoundEffects.DND_HINT, denied.enter(SoundRule(SoundMode.SILENT)))
        assertEquals(AudioManager.RINGER_MODE_NORMAL, audio.ringerMode)
    }

    @Test fun keepChangesNothing() {
        audio.ringerMode = AudioManager.RINGER_MODE_VIBRATE
        sound.enter(SoundRule())
        sound.leave()
        assertEquals(AudioManager.RINGER_MODE_VIBRATE, audio.ringerMode)
    }

    @Test fun ringtoneNeedsWriteSettings() {
        val hint = sound.enter(SoundRule(ringtone = "content://tone/new"))
        assertEquals(SoundEffects.WRITE_SETTINGS_HINT, hint)
        assertEquals("content://tone/old", ringtone)
    }

    @Test fun ringtoneSetAndRestored() {
        canWrite = true
        sound.enter(SoundRule(ringtone = "content://tone/new"))
        assertEquals("content://tone/new", ringtone)
        sound.leave()
        assertEquals("content://tone/old", ringtone)
    }
}
