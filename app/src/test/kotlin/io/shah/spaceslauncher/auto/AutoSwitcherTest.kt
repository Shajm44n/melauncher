package io.shah.spaceslauncher.auto

import io.shah.spaceslauncher.control.SpaceController
import io.shah.spaceslauncher.model.AutoSwitch
import io.shah.spaceslauncher.ui.FakeConfigRepository
import io.shah.spaceslauncher.ui.FakeEffects
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.ZoneOffset

class AutoSwitcherTest {
    private val store = FakeConfigRepository(autoConfig())
    private var now = mon(10)
    private val armed = mutableListOf<Long>()
    private val auto = AutoSwitcher(store, SpaceController(store, FakeEffects()) { now }, clock = { now }, zone = { ZoneOffset.UTC },
        sensors = { Sensors() }, onArm = { armed += now })

    @Test fun switchesAndRecords() = runTest {
        auto.check()
        val c = store.config.value!!
        assertEquals("work", c.currentId)
        assertEquals(AutoSwitch("work", "routine", "weekday schedule", mon(10)), c.lastAuto)
        assertEquals(listOf("work-weekdays"), c.ruleState.activeIds)
        assertEquals(listOf(mon(10)), armed)
    }

    @Test fun undoGoesBackAndHolds() = runTest {
        auto.check()
        auto.undo()
        assertEquals("routine", store.config.value!!.currentId)
        assertNull(store.config.value!!.lastAuto)
        now = mon(11)
        auto.check()
        assertEquals("routine", store.config.value!!.currentId)
        now = mon(17, 30)
        auto.check()
        assertEquals("routine", store.config.value!!.currentId)
    }

    @Test fun ruleEndGoesBack() = runTest {
        auto.check()
        now = mon(17, 31)
        auto.check()
        val c = store.config.value!!
        assertEquals("routine", c.currentId)
        assertEquals("weekday schedule ended", c.lastAuto?.reason)
    }

    @Test fun focusEndSwitchesBack() = runTest {
        store.update { it.copy(currentId = "focus", enteredAtMs = mon(10), previousId = "work", ruleState = io.shah.spaceslauncher.model.RuleState(listOf("work-weekdays"), "routine"), spaces = it.spaces + io.shah.spaceslauncher.model.Presets.builtIn().first { s -> s.id == "focus" }) }
        now = mon(10, 30); auto.check()
        assertEquals("focus", store.config.value!!.currentId)
        now = mon(10, 50); auto.check()
        val c = store.config.value!!
        assertEquals("work", c.currentId)
        assertEquals(AutoSwitch("work", "focus", AutoSwitch.FOCUS_DONE, mon(10, 50)), c.lastAuto)
    }

    @Test fun coldStartKeepsAWifiRule() = runTest {
        var sensors = Sensors(wifi = "Home")
        val wifiAuto = AutoSwitcher(store, SpaceController(store, FakeEffects()) { now }, clock = { now }, zone = { ZoneOffset.UTC }, sensors = { sensors })
        store.update { it.copy(rules = listOf(io.shah.spaceslauncher.model.Rule("home", "work", io.shah.spaceslauncher.model.Trigger.Wifi("Home"), enabled = true))) }
        now = mon(20); wifiAuto.check()
        assertEquals("work", store.config.value!!.currentId)
        sensors = Sensors(wifi = null, wifiKnown = false) // process restarted; the network isn't reported yet
        wifiAuto.check()
        assertEquals("work", store.config.value!!.currentId)
    }
}
