package io.shah.spaceslauncher.switching

import io.shah.spaceslauncher.model.LauncherConfig
import io.shah.spaceslauncher.model.Rule
import io.shah.spaceslauncher.model.RuleState
import io.shah.spaceslauncher.model.Space
import io.shah.spaceslauncher.model.ThemeId
import io.shah.spaceslauncher.model.Trigger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

class RuleEngineTest {
    private val zone = ZoneOffset.UTC
    /** 2026-12-14 is a Monday. */
    private fun at(day: Int, h: Int, m: Int = 0) = LocalDateTime.of(2026, 12, day, h, m).toInstant(zone).toEpochMilli()
    private fun ctx(ms: Long, bt: Set<String> = emptySet()) = RuleContext(ms, zone, bt)

    private val weekdays = setOf(1, 2, 3, 4, 5)
    private val work = Rule("r-work", "a", Trigger.Schedule(weekdays, 9 * 60, 17 * 60 + 30), enabled = true)
    private val family = Rule("r-fam", "b", Trigger.Schedule(weekdays, 17 * 60, 22 * 60), enabled = true)

    private fun cfg(rules: List<Rule>, current: String = "c", state: RuleState = RuleState()) = LauncherConfig(
        spaces = listOf("a", "b", "c", "d").map { Space(it, it.uppercase(), ThemeId.GLASS) },
        currentId = current, homeSpaceId = "c", dock = emptyList(), rules = rules, ruleState = state,
    )

    @Test fun scheduleCrossesMidnight() {
        val sleep = Rule("r-sleep", "a", Trigger.Schedule(setOf(1), 22 * 60, 7 * 60), enabled = true)
        val c = cfg(listOf(sleep))
        assertEquals(listOf(sleep), RuleEngine.active(c, ctx(at(14, 23))))
        assertEquals(listOf(sleep), RuleEngine.active(c, ctx(at(15, 6, 59))))
        assertEquals(emptyList<Rule>(), RuleEngine.active(c, ctx(at(15, 7))))
        assertEquals(emptyList<Rule>(), RuleEngine.active(c, ctx(at(15, 23))))
    }

    @Test fun disabledAndOrphanRulesNeverHold() {
        val c = cfg(listOf(work.copy(enabled = false), work.copy(id = "x", spaceId = "gone")))
        assertEquals(emptyList<Rule>(), RuleEngine.active(c, ctx(at(14, 10))))
    }

    @Test fun priorityWins() {
        val d = RuleEngine.evaluate(cfg(listOf(family, work)), ctx(at(14, 17, 10)))
        assertEquals("b", d.switchTo)
        assertEquals(RuleState(listOf("r-fam", "r-work"), returnTo = "c"), d.state)
    }

    @Test fun manualHoldsUntilEvent() {
        val held = cfg(listOf(work, family), current = "d", state = RuleState(listOf("r-work"), "c"))
        assertNull(RuleEngine.evaluate(held, ctx(at(14, 12))).switchTo)
        val next = RuleEngine.evaluate(cfg(listOf(family, work), current = "d", state = RuleState(listOf("r-work"), "c")), ctx(at(14, 17, 5)))
        assertEquals("b", next.switchTo)
        assertEquals("c", next.state.returnTo)
    }

    @Test fun ruleEndReturnsToPrevious() {
        val d = RuleEngine.evaluate(cfg(listOf(work), current = "a", state = RuleState(listOf("r-work"), "d")), ctx(at(14, 17, 30)))
        assertEquals("d", d.switchTo)
        assertEquals(RuleState(), d.state)
        val home = RuleEngine.evaluate(cfg(listOf(work), current = "a", state = RuleState(listOf("r-work"), null)), ctx(at(14, 18)))
        assertEquals("c", home.switchTo)
    }

    @Test fun ruleEndRespectsManualMove() {
        val d = RuleEngine.evaluate(cfg(listOf(work), current = "b", state = RuleState(listOf("r-work"), "d")), ctx(at(14, 17, 30)))
        assertNull(d.switchTo)
        assertEquals(RuleState(), d.state)
    }

    @Test fun alreadyThereDoesNotSwitch() {
        val d = RuleEngine.evaluate(cfg(listOf(work), current = "a"), ctx(at(14, 10)))
        assertNull(d.switchTo)
        assertEquals(listOf("r-work"), d.state.activeIds)
    }

    @Test fun bluetoothActive() {
        val car = Rule("r-car", "d", Trigger.Bluetooth("AA:BB", "Car"), enabled = true)
        val c = cfg(listOf(car))
        assertEquals(emptyList<Rule>(), RuleEngine.active(c, ctx(at(14, 10))))
        val d = RuleEngine.evaluate(c, ctx(at(14, 10), bt = setOf("AA:BB")))
        assertEquals("d", d.switchTo)
        assertEquals("Car connected", d.reason)
    }

    @Test fun skipToday() {
        val c = RuleEngine.skipToday(cfg(listOf(work)), "r-work", at(14, 8, 55), zone)
        assertEquals(emptyList<Rule>(), RuleEngine.active(c, ctx(at(14, 9))))
        assertEquals(emptyList<Rule>(), RuleEngine.active(c, ctx(at(14, 17))))
        assertEquals(listOf(work), RuleEngine.active(c, ctx(at(15, 9))))
    }

    @Test fun laterStartsFifteenMinutesOn() {
        val c = RuleEngine.later(cfg(listOf(work)), "r-work", at(14, 8, 55), zone)
        assertEquals(emptyList<Rule>(), RuleEngine.active(c, ctx(at(14, 9, 5))))
        assertEquals(at(14, 9, 15), RuleEngine.nextChange(c, at(14, 9, 5), zone))
        assertEquals(listOf(work), RuleEngine.active(c, ctx(at(14, 9, 15))))
    }

    @Test fun nextChange() {
        val c = cfg(listOf(work, family))
        assertEquals(at(14, 9), RuleEngine.nextChange(c, at(14, 8), zone))
        assertEquals(at(14, 17), RuleEngine.nextChange(c, at(14, 9), zone))
        assertEquals(at(15, 9), RuleEngine.nextChange(c, at(14, 22), zone))
        assertEquals(at(21, 9), RuleEngine.nextChange(c, at(18, 22), zone))
        assertNull(RuleEngine.nextChange(cfg(listOf(work.copy(enabled = false))), at(14, 8), zone))
    }

    @Test fun nextStartForHeadsUp() {
        val (rule, ms) = RuleEngine.nextStart(cfg(listOf(work)), at(14, 8), zone)!!
        assertEquals("r-work", rule.id)
        assertEquals(at(14, 9), ms)
        assertEquals("weekday schedule", RuleEngine.describe(rule))
    }
}
