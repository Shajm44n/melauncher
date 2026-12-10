package io.shah.spaceslauncher.analytics

import io.shah.spaceslauncher.model.AppAccess
import io.shah.spaceslauncher.model.AutoSwitch
import io.shah.spaceslauncher.model.Presets
import io.shah.spaceslauncher.model.Rule
import io.shah.spaceslauncher.model.Space
import io.shah.spaceslauncher.model.ThemeId
import io.shah.spaceslauncher.model.Trigger
import org.junit.Assert.assertEquals
import org.junit.Test

class ConfigEventsTest {
    private val c = Presets.initialConfig(setOf("work", "family"), ThemeId.MONO).copy(currentId = "work")

    private fun names(old: io.shah.spaceslauncher.model.LauncherConfig, new: io.shah.spaceslauncher.model.LauncherConfig) =
        ConfigEvents.diff(old, new).onEach { assertEquals("leaks: $it", true, Privacy.allows(it)) }

    @Test fun manualAndAutomaticSwitches() {
        assertEquals(listOf(Event("space_switched", mapOf("to" to "family", "how" to "manual"))), names(c, c.copy(currentId = "family")))
        val auto = c.copy(currentId = "family", lastAuto = AutoSwitch("family", "work", "weekday schedule", 1L))
        assertEquals(listOf(Event("space_switched", mapOf("to" to "family", "how" to "rule"))), names(c, auto))
    }

    @Test fun customSpacesAreNamedCustom() {
        val custom = c.copy(spaces = c.spaces + Space("custom-1", "Mum's", ThemeId.FROST))
        assertEquals(listOf(Event("space_added", mapOf("kind" to "custom", "theme" to "frost"))), names(c, custom))
        assertEquals(listOf(Event("space_switched", mapOf("to" to "custom", "how" to "manual"))), names(custom, custom.copy(currentId = "custom-1")))
    }

    @Test fun lookStyleRulesAndFeatures() {
        val work = c.spaces.first { it.id == "work" }
        val styled = c.copy(spaces = c.spaces.map { if (it.id == "work") it.copy(theme = ThemeId.FROST, appAccess = AppAccess.GLASS) else it })
        assertEquals(
            listOf(Event("theme_changed", mapOf("space" to "work", "theme" to "frost")), Event("open_apps_changed", mapOf("space" to "work", "style" to "glass"))),
            names(c, styled),
        )
        val rule = Rule("work-x", work.id, Trigger.Wifi("Office SSID"), enabled = true)
        assertEquals(listOf(Event("rule_added", mapOf("space" to "work", "trigger" to "wifi"))), names(c, c.copy(rules = c.rules + rule)))
        assertEquals(listOf(Event("feature_changed", mapOf("feature" to "double_tap_lock", "on" to true))), names(c, c.copy(doubleTapLock = true)))
    }
}
