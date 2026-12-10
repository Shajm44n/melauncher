package io.shah.spaceslauncher.effects

import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.shah.spaceslauncher.model.Presets
import io.shah.spaceslauncher.ui.HeldSummary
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
    private val effects = DeviceSpaceEffects(WallpaperApplier(context), QuietNotifications(context)) { now }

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
}
