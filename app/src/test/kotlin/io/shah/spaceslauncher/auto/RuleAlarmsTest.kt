package io.shah.spaceslauncher.auto

import android.app.AlarmManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class RuleAlarmsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val alarms = shadowOf(context.getSystemService(AlarmManager::class.java))

    @Test fun armsNextChange() {
        RuleAlarms(context).arm(autoConfig(), mon(8), ZoneOffset.UTC)
        val times = alarms.scheduledAlarms.map { it.triggerAtTime }.sorted()
        assertEquals(listOf(mon(8, 55), mon(9)), times)
    }

    @Test fun noHeadsUpWhenOff() {
        RuleAlarms(context).arm(autoConfig().copy(headsUpMinutes = 0), mon(8), ZoneOffset.UTC)
        assertEquals(listOf(mon(9)), alarms.scheduledAlarms.map { it.triggerAtTime })
    }

    @Test fun rearmingReplaces() {
        val r = RuleAlarms(context)
        r.arm(autoConfig(), mon(8), ZoneOffset.UTC)
        r.arm(autoConfig(), mon(10), ZoneOffset.UTC)
        assertEquals(listOf(mon(17, 30), mon(8, 55, day = 15)), alarms.scheduledAlarms.map { it.triggerAtTime }.sorted())
    }
}
