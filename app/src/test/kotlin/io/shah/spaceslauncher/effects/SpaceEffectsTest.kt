package io.shah.spaceslauncher.effects

import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.shah.spaceslauncher.model.Presets
import io.shah.spaceslauncher.ui.HeldSummary
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-mdpi")
class SpaceEffectsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val nm = context.getSystemService(NotificationManager::class.java)
    private val focus = Presets.builtIn().first { it.id == "focus" }
    private val family = Presets.builtIn().first { it.id == "family" }
    private var now = 1_000_000L
    private val effects = DeviceSpaceEffects(WallpaperApplier(context), QuietNotifications(context), clock = { now })

    @Before fun dndOff() { nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL) }

    @Test fun quietSpaceWithoutAccessSwitchesAndReportsHint() = runTest {
        shadowOf(nm).setNotificationPolicyAccessGranted(false)
        val result = effects.onEnter(focus)
        assertEquals("Allow Do Not Disturb access to keep Focus quiet", result.hint)
    }

    @Test fun quietSpaceWithAccessHasNoHint() = runTest {
        shadowOf(nm).setNotificationPolicyAccessGranted(true)
        assertNull(effects.onEnter(focus).hint)
        assertEquals(NotificationManager.INTERRUPTION_FILTER_PRIORITY, nm.currentInterruptionFilter)
    }

    @Test fun heldSummaryOnlyAfterTenMinutes() = runTest {
        shadowOf(nm).setNotificationPolicyAccessGranted(true)
        val entered = now
        effects.onEnter(focus)
        now = entered + 9 * 60_000
        assertNull(effects.onLeave(focus, entered))
        effects.onEnter(focus)
        now = entered + 80 * 60_000
        assertEquals(HeldSummary("Focus", 80), effects.onLeave(focus, entered))
        assertNull(effects.onLeave(family, entered)) // not a quiet Space
    }

    @Test fun soundFollowsTheSpace() = runTest {
        shadowOf(nm).setNotificationPolicyAccessGranted(true)
        val audio = context.getSystemService(android.media.AudioManager::class.java)
        audio.ringerMode = android.media.AudioManager.RINGER_MODE_NORMAL
        val fx = DeviceSpaceEffects(WallpaperApplier(context), QuietNotifications(context), clock = { now }, sound = SoundEffects(context, canWrite = { false }, getRingtone = { null }, setRingtone = {}))
        val vibrate = family.copy(sound = io.shah.spaceslauncher.model.SoundRule(io.shah.spaceslauncher.model.SoundMode.VIBRATE))
        fx.onEnter(vibrate)
        assertEquals(android.media.AudioManager.RINGER_MODE_VIBRATE, audio.ringerMode)
        fx.onLeave(vibrate, now)
        assertEquals(android.media.AudioManager.RINGER_MODE_NORMAL, audio.ringerMode)
    }

    @Test fun heldSummaryListsTopApps() = runTest {
        shadowOf(nm).setNotificationPolicyAccessGranted(true)
        var since = -1L
        val fx = DeviceSpaceEffects(WallpaperApplier(context), QuietNotifications(context), clock = { now }, heldApps = { ms -> since = ms; listOf("WhatsApp" to 7, "Gmail" to 3) })
        val entered = now
        fx.onEnter(focus)
        now = entered + 80 * 60_000
        assertEquals(HeldSummary("Focus", 80, listOf("WhatsApp" to 7, "Gmail" to 3)), fx.onLeave(focus, entered))
        assertEquals(entered, since)
    }

    @Test fun leaveRestoresEvenIfSpaceNoLongerQuiet() = runTest {
        shadowOf(nm).setNotificationPolicyAccessGranted(true)
        effects.onEnter(focus)
        effects.onLeave(focus.copy(quiet = focus.quiet.copy(enabled = false)), now) // quiet was switched off in the editor
        assertEquals(NotificationManager.INTERRUPTION_FILTER_ALL, nm.currentInterruptionFilter)
    }

    @Test fun changedTurnsDndOffWhenQuietSwitchedOff() = runTest {
        shadowOf(nm).setNotificationPolicyAccessGranted(true)
        effects.onEnter(focus)
        effects.onChanged(focus.copy(quiet = focus.quiet.copy(enabled = false)))
        assertEquals(NotificationManager.INTERRUPTION_FILTER_ALL, nm.currentInterruptionFilter)
        effects.onChanged(focus)
        assertEquals(NotificationManager.INTERRUPTION_FILTER_PRIORITY, nm.currentInterruptionFilter)
    }

    @Test fun accessHintShownOncePerSpace() = runTest {
        shadowOf(nm).setNotificationPolicyAccessGranted(false)
        assertEquals("Allow Do Not Disturb access to keep Focus quiet", effects.onEnter(focus).hint)
        assertNull(effects.onEnter(focus).hint)
    }

    @Test fun quickSwitchesWriteOnlyTheLatestWallpaper() = runTest {
        var writes = 0
        val applier = WallpaperApplier(context, dispatcher = kotlinx.coroutines.test.StandardTestDispatcher(testScheduler), write = { writes++ })
        val fx = DeviceSpaceEffects(applier, QuietNotifications(context), { now }, wallpaperScope = backgroundScope)
        fx.onEnter(family)
        fx.onEnter(Presets.builtIn().first { it.id == "work" })
        runCurrent() // advanceUntilIdle ignores backgroundScope work
        assertEquals(1, writes)
    }
}
