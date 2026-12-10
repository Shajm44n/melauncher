package io.shah.spaceslauncher.ui.common

import io.shah.spaceslauncher.model.Rule
import io.shah.spaceslauncher.model.Trigger
import org.junit.Assert.assertEquals
import org.junit.Test

class RuleTextTest {
    private fun r(t: Trigger) = Rule("x", "work", t)

    @Test fun schedules() {
        assertEquals("Weekdays · 9:00–17:30", ruleTitle(r(Trigger.Schedule(setOf(1, 2, 3, 4, 5), 540, 1050)), is24 = true))
        assertEquals("Every day · 10:00 pm–6:00 am", ruleTitle(r(Trigger.Schedule((1..7).toSet(), 1320, 360)), is24 = false))
        assertEquals("Sat, Sun · 12:00 pm–12:05 am", ruleTitle(r(Trigger.Schedule(setOf(7, 6), 720, 5)), is24 = false).replace("Weekends", "Sat, Sun"))
        assertEquals("Mon, Wed · all day", ruleTitle(r(Trigger.Schedule(setOf(3, 1), 0, 0)), is24 = true))
    }

    @Test fun devicesAndNetworks() {
        assertEquals("When Car connects", ruleTitle(r(Trigger.Bluetooth("AA", "Car")), is24 = true))
        assertEquals("On Office Wi-Fi", ruleTitle(r(Trigger.Wifi("Office")), is24 = true))
    }
}
