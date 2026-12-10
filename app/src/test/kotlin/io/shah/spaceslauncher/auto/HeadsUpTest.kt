package io.shah.spaceslauncher.auto

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import io.shah.spaceslauncher.control.SpaceController
import io.shah.spaceslauncher.ui.FakeConfigRepository
import io.shah.spaceslauncher.ui.FakeEffects
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class HeadsUpTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val nm = shadowOf(context.getSystemService(NotificationManager::class.java))
    private val store = FakeConfigRepository(autoConfig())
    private var now = mon(8, 55)
    private val auto = AutoSwitcher(store, SpaceController(store, FakeEffects()) { now }, clock = { now }, zone = { ZoneOffset.UTC }, sensors = { Sensors() })
    private val headsUp = HeadsUp(context)

    @Test fun showsSpaceReasonAndActions() {
        headsUp.show(autoConfig(), "work-weekdays", mon(8, 55), ZoneOffset.UTC, is24 = true)
        val n = nm.allNotifications.single()
        assertEquals("Switching to Work at 9:00", n.extras.getString("android.title"))
        assertEquals("In 5 min · weekday schedule", n.extras.getString("android.text"))
        assertEquals(listOf("Skip today", "Later (15 min)"), n.actions.map { it.title.toString() })
    }

    @Test fun skipTodaySuppresses() = runTest {
        headsUp.show(autoConfig(), "work-weekdays", mon(8, 55), ZoneOffset.UTC, is24 = true)
        RuleReceiver.handle(Intent(RuleReceiver.ACTION_SKIP).putExtra(RuleReceiver.EXTRA_RULE, "work-weekdays"), auto, ConnectedDevices(context), headsUp)
        assertEquals(0, nm.allNotifications.size)
        now = mon(9, 1)
        auto.check()
        assertEquals("routine", store.config.value!!.currentId)
        now = mon(9, 0, day = 15)
        auto.check()
        assertEquals("work", store.config.value!!.currentId)
    }

    @Test fun laterStartsFifteenMinutesOn() = runTest {
        RuleReceiver.handle(Intent(RuleReceiver.ACTION_LATER).putExtra(RuleReceiver.EXTRA_RULE, "work-weekdays"), auto, ConnectedDevices(context), headsUp)
        now = mon(9, 5); auto.check()
        assertEquals("routine", store.config.value!!.currentId)
        now = mon(9, 15); auto.check()
        assertEquals("work", store.config.value!!.currentId)
    }

    @Test fun lateAlarmSaysTheTimeLeft() {
        headsUp.show(autoConfig(), "work-weekdays", mon(8, 58), ZoneOffset.UTC, is24 = true)
        assertEquals("In 2 min · weekday schedule", nm.allNotifications.single().extras.getString("android.text"))
    }

    @Test fun noHeadsUpAfterTheStartOrWhenAlreadyThere() {
        headsUp.show(autoConfig(), "work-weekdays", mon(9, 2), ZoneOffset.UTC, is24 = true)
        assertEquals(0, nm.allNotifications.size)
        headsUp.show(autoConfig().copy(currentId = "work"), "work-weekdays", mon(8, 55), ZoneOffset.UTC, is24 = true)
        assertEquals(0, nm.allNotifications.size)
    }
}
